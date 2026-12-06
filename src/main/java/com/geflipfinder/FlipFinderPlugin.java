package com.geflipfinder;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "GE Flip Finder",
	description = "Ranks Grand Exchange flips by margin after tax, using OSRS Wiki real-time prices",
	tags = {"grand exchange", "ge", "flipping", "margin", "prices", "merching"}
)
public class FlipFinderPlugin extends Plugin
{
	private static final long REFRESH_SECONDS = 60;

	@Inject
	private FlipFinderConfig config;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private WikiPriceClient priceClient;

	private FlipFinderPanel panel;
	private NavigationButton navButton;
	private ScheduledFuture<?> refreshTask;

	// Last successful fetch; read and written only on the Swing thread.
	private List<MarketItem> market = Collections.emptyList();
	private long fetchedAtMillis;
	private String lastError;
	private volatile boolean fetching;

	@Override
	protected void startUp()
	{
		panel = new FlipFinderPanel(this::refreshNow);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("GE Flip Finder")
			.icon(icon)
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		refreshTask = executor.scheduleAtFixedRate(this::refreshNow, 0, REFRESH_SECONDS, TimeUnit.SECONDS);
	}

	@Override
	protected void shutDown()
	{
		if (refreshTask != null)
		{
			refreshTask.cancel(false);
			refreshTask = null;
		}
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		panel = null;
		market = Collections.emptyList();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!FlipFinderConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("fetchWikiPrices".equals(event.getKey()))
		{
			refreshNow();
		}
		else
		{
			SwingUtilities.invokeLater(this::render);
		}
	}

	private void refreshNow()
	{
		if (!config.fetchWikiPrices())
		{
			SwingUtilities.invokeLater(() ->
			{
				if (panel != null)
				{
					panel.showMessage("Live prices are off",
						"Turn on <b>Fetch live prices</b> in this plugin's settings (the wrench icon in the "
							+ "Plugin Hub list, or Configuration → GE Flip Finder). It downloads public prices "
							+ "from the OSRS Wiki once a minute.");
				}
			});
			return;
		}
		if (fetching)
		{
			return;
		}
		fetching = true;
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.setRefreshing(true);
			}
		});
		priceClient.fetchMarket().whenComplete((items, err) ->
		{
			fetching = false;
			SwingUtilities.invokeLater(() ->
			{
				if (err != null)
				{
					log.debug("Price refresh failed", err);
					Throwable cause = err.getCause() != null ? err.getCause() : err;
					lastError = cause.getMessage() != null ? cause.getMessage() : cause.toString();
				}
				else
				{
					market = items;
					fetchedAtMillis = System.currentTimeMillis();
					lastError = null;
				}
				if (panel != null)
				{
					panel.setRefreshing(false);
				}
				render();
			});
		});
	}

	/** Re-scores the last fetched market with the current settings. Swing thread only. */
	private void render()
	{
		if (panel == null)
		{
			return;
		}
		if (!config.fetchWikiPrices())
		{
			refreshNow();
			return;
		}
		if (market.isEmpty())
		{
			if (lastError != null)
			{
				panel.showMessage("Couldn't load prices", "The OSRS Wiki price API didn't answer: "
					+ lastError + ". It will try again in a minute, or press Refresh.");
			}
			return;
		}
		FlipScorer.Settings s = new FlipScorer.Settings();
		s.budget = Math.max(1, config.budget());
		s.minVolume = Math.max(0, config.minVolume());
		s.maxPrice = Math.max(0, config.maxPrice());
		s.minMargin = config.minMargin();
		s.maxAgeMinutes = config.maxAgeMinutes();
		s.maxSpikePercent = config.maxSpikePercent();
		s.fillShare = config.fillSharePercent() / 100.0;
		s.f2pOnly = config.f2pOnly();
		s.sort = config.sortOrder();
		List<Flip> flips = FlipScorer.score(market, s, fetchedAtMillis / 1000);
		int max = Math.max(1, config.maxResults());
		panel.showFlips(flips.subList(0, Math.min(max, flips.size())), flips.size(), fetchedAtMillis, s.sort, lastError);
	}

	@Provides
	FlipFinderConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(FlipFinderConfig.class);
	}
}
