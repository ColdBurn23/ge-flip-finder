package com.geflipfinder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import net.runelite.client.util.QuantityFormatter;

/**
 * Side panel listing ranked flips. All methods must be called on the Swing event thread.
 */
class FlipFinderPanel extends PluginPanel
{
	private static final Color PROFIT = new Color(98, 210, 111);
	private static final Color TAX = new Color(232, 107, 85);
	private static final Color GOLD = new Color(242, 182, 50);
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

	// Room for the item name beside the profit figure (panel width minus padding and the profit label).
	private static final int NAME_WIDTH = PluginPanel.PANEL_WIDTH - 95;

	private final JLabel status = new JLabel();
	private final JLabel summary = new JLabel();
	private final JPanel list = new JPanel();
	private final JButton refresh = new JButton("Refresh");

	FlipFinderPanel(Runnable onRefresh)
	{
		super(false);
		setLayout(new BorderLayout());
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel header = new JPanel(new BorderLayout(0, 4));
		header.setOpaque(false);
		header.setBorder(new EmptyBorder(0, 0, 8, 0));

		JLabel title = new JLabel("GE Flip Finder");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(GOLD);
		header.add(title, BorderLayout.NORTH);

		JPanel statusRow = new JPanel(new BorderLayout(6, 0));
		statusRow.setOpaque(false);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		summary.setFont(FontManager.getRunescapeSmallFont());
		summary.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		JPanel labels = new JPanel(new GridLayout(2, 1));
		labels.setOpaque(false);
		labels.add(status);
		labels.add(summary);
		statusRow.add(labels, BorderLayout.CENTER);
		refresh.setFocusable(false);
		refresh.addActionListener(e -> onRefresh.run());
		statusRow.add(refresh, BorderLayout.EAST);
		header.add(statusRow, BorderLayout.CENTER);

		add(header, BorderLayout.NORTH);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		JPanel listWrap = new JPanel(new BorderLayout());
		listWrap.setOpaque(false);
		listWrap.add(list, BorderLayout.NORTH);
		add(listWrap, BorderLayout.CENTER);

		showMessage("Loading…", "");
	}

	void showMessage(String statusText, String body)
	{
		status.setText(statusText);
		summary.setText("");
		list.removeAll();
		if (!body.isEmpty())
		{
			JLabel msg = new JLabel("<html>" + body + "</html>");
			msg.setFont(FontManager.getRunescapeSmallFont());
			msg.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			msg.setBorder(new EmptyBorder(8, 0, 0, 0));
			list.add(msg);
		}
		list.revalidate();
		list.repaint();
	}

	void setRefreshing(boolean refreshing)
	{
		refresh.setEnabled(!refreshing);
		if (refreshing)
		{
			status.setText("Fetching prices…");
		}
	}

	void showFlips(List<Flip> flips, int total, long fetchedAtMillis, SortOrder sort, String error)
	{
		status.setText(error != null
			? "Refresh failed, showing " + TIME.format(Instant.ofEpochMilli(fetchedAtMillis))
			: "Updated " + TIME.format(Instant.ofEpochMilli(fetchedAtMillis)));
		status.setForeground(error != null ? TAX : ColorScheme.LIGHT_GRAY_COLOR);
		status.setToolTipText(error);
		summary.setText(total + " items · " + sort.shortLabel());

		list.removeAll();
		if (flips.isEmpty())
		{
			JLabel msg = new JLabel("<html>No items pass your filters. Try a lower min volume or a bigger budget in the plugin settings.</html>");
			msg.setFont(FontManager.getRunescapeSmallFont());
			msg.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			list.add(msg);
		}
		int rank = 1;
		for (Flip f : flips)
		{
			list.add(row(rank++, f));
			list.add(javax.swing.Box.createVerticalStrut(3));
		}
		list.revalidate();
		list.repaint();
	}

	private JPanel row(int rank, Flip f)
	{
		JPanel row = new JPanel(new BorderLayout(0, 2));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));

		JPanel top = new JPanel(new BorderLayout(6, 0));
		top.setOpaque(false);
		// HTML with a fixed width lets long names wrap instead of being cut off.
		JLabel name = new JLabel("<html><body style='width:" + NAME_WIDTH + "px'>"
			+ escape(rank + ". " + f.getName() + (f.isMembers() ? "" : " (F2P)")) + "</body></html>");
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		JLabel profit = new JLabel("+" + QuantityFormatter.quantityToStackSize(f.getProfit()));
		profit.setFont(FontManager.getRunescapeBoldFont());
		profit.setForeground(PROFIT);
		profit.setHorizontalAlignment(SwingConstants.RIGHT);
		profit.setVerticalAlignment(SwingConstants.TOP);
		top.add(name, BorderLayout.CENTER);
		top.add(profit, BorderLayout.EAST);

		JPanel lines = new JPanel(new GridLayout(2, 1));
		lines.setOpaque(false);
		lines.add(small("Buy " + QuantityFormatter.formatNumber(f.getBuyAt())
			+ "  →  Sell " + QuantityFormatter.formatNumber(f.getSellAt()), ColorScheme.LIGHT_GRAY_COLOR));
		lines.add(small(String.format("Margin %s · ROI %.1f%% · Qty %s",
			QuantityFormatter.quantityToStackSize(f.getMargin()), f.getRoiPercent(),
			QuantityFormatter.quantityToStackSize(f.getQuantity())), GOLD));

		row.add(top, BorderLayout.NORTH);
		row.add(lines, BorderLayout.CENTER);

		row.setToolTipText(String.format("<html><b>%s</b><br>"
				+ "Buy at %s, sell at %s<br>"
				+ "GE tax %s each, margin %s after tax<br>"
				+ "Buy limit %s · traded last hour %s<br>"
				+ "Cash tied up %s · price age %d min · off 1h avg %.1f%%<br>"
				+ "<i>Click to open the wiki price page</i></html>",
			escape(f.getName()), QuantityFormatter.formatNumber(f.getBuyAt()), QuantityFormatter.formatNumber(f.getSellAt()),
			QuantityFormatter.formatNumber(f.getTax()), QuantityFormatter.formatNumber(f.getMargin()),
			f.getBuyLimit() > 0 ? QuantityFormatter.formatNumber(f.getBuyLimit()) : "unknown",
			QuantityFormatter.formatNumber(f.getVolume1h()),
			QuantityFormatter.quantityToStackSize((long) f.getQuantity() * f.getBuyAt()),
			f.getAgeMinutes(), f.getSpikePercent()));
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				LinkBrowser.browse("https://prices.runescape.wiki/osrs/item/" + f.getItemId());
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		});
		return row;
	}

	private static String escape(String text)
	{
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static JLabel small(String text, Color color)
	{
		JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(color);
		return l;
	}
}
