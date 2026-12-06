package com.geflipfinder;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Reads the OSRS Wiki real-time prices API. All requests run on the OkHttp thread pool.
 * API docs: https://oldschool.runescape.wiki/w/RuneScape:Real-time_Prices
 */
@Slf4j
@Singleton
public class WikiPriceClient
{
	private static final String API = "https://prices.runescape.wiki/api/v1/osrs/";
	// The wiki asks API users for a descriptive User-Agent.
	private static final String USER_AGENT = "RuneLite GE Flip Finder plugin";
	private static final long MAPPING_TTL_MS = 6 * 60 * 60 * 1000L;

	private final OkHttpClient http;
	private final Gson gson;

	private volatile List<Mapping> mapping;
	private volatile long mappingFetchedAt;

	@Inject
	WikiPriceClient(OkHttpClient http, Gson gson)
	{
		this.http = http;
		this.gson = gson;
	}

	/** Item metadata from /mapping. Field names match the API's JSON. */
	static class Mapping
	{
		int id;
		String name;
		boolean members;
		Integer limit;
	}

	/** One entry of /latest. */
	static class Latest
	{
		Integer high;
		Long highTime;
		Integer low;
		Long lowTime;
	}

	/** One entry of /1h. */
	static class Hourly
	{
		Integer avgHighPrice;
		Long highPriceVolume;
		Integer avgLowPrice;
		Long lowPriceVolume;
	}

	/** Fetches latest prices and 1h volumes (and the item list when stale) and joins them. */
	public CompletableFuture<List<MarketItem>> fetchMarket()
	{
		CompletableFuture<List<Mapping>> mappingFuture;
		if (mapping != null && System.currentTimeMillis() - mappingFetchedAt < MAPPING_TTL_MS)
		{
			mappingFuture = CompletableFuture.completedFuture(mapping);
		}
		else
		{
			mappingFuture = get("mapping").thenApply(json ->
			{
				List<Mapping> m = gson.fromJson(json, new TypeToken<List<Mapping>>()
				{
				}.getType());
				mapping = m;
				mappingFetchedAt = System.currentTimeMillis();
				return m;
			});
		}
		CompletableFuture<Map<String, Latest>> latestFuture = get("latest").thenApply(json ->
			gson.fromJson(json.getAsJsonObject().get("data"), new TypeToken<Map<String, Latest>>()
			{
			}.getType()));
		CompletableFuture<Map<String, Hourly>> hourlyFuture = get("1h").thenApply(json ->
			gson.fromJson(json.getAsJsonObject().get("data"), new TypeToken<Map<String, Hourly>>()
			{
			}.getType()));

		return CompletableFuture.allOf(mappingFuture, latestFuture, hourlyFuture)
			.thenApply(v -> join(mappingFuture.join(), latestFuture.join(), hourlyFuture.join()));
	}

	static List<MarketItem> join(List<Mapping> mapping, Map<String, Latest> latest, Map<String, Hourly> hourly)
	{
		List<MarketItem> items = new ArrayList<>();
		for (Mapping m : mapping)
		{
			String key = Integer.toString(m.id);
			Latest l = latest.get(key);
			Hourly h = hourly.get(key);
			if (l == null || h == null || m.name == null)
			{
				continue;
			}
			items.add(new MarketItem(m.id, m.name, m.members, nz(m.limit),
				nz(l.high), nz(l.low), nz(l.highTime), nz(l.lowTime),
				nz(h.avgHighPrice), nz(h.avgLowPrice), nz(h.highPriceVolume), nz(h.lowPriceVolume)));
		}
		return items;
	}

	private static int nz(Integer v)
	{
		return v == null ? 0 : v;
	}

	private static long nz(Long v)
	{
		return v == null ? 0 : v;
	}

	private CompletableFuture<JsonElement> get(String endpoint)
	{
		CompletableFuture<JsonElement> future = new CompletableFuture<>();
		Request request = new Request.Builder()
			.url(API + endpoint)
			.header("User-Agent", USER_AGENT)
			.build();
		http.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				future.completeExceptionally(e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (ResponseBody body = response.body())
				{
					if (!response.isSuccessful() || body == null)
					{
						future.completeExceptionally(new IOException(endpoint + " returned HTTP " + response.code()));
						return;
					}
					JsonElement json = gson.fromJson(body.charStream(), JsonElement.class);
					if (json == null || (!json.isJsonArray() && !(json instanceof JsonObject)))
					{
						future.completeExceptionally(new IOException(endpoint + " returned unexpected data"));
						return;
					}
					future.complete(json);
				}
				catch (Exception e)
				{
					log.debug("Failed to read {}", endpoint, e);
					future.completeExceptionally(e);
				}
			}
		});
		return future;
	}
}
