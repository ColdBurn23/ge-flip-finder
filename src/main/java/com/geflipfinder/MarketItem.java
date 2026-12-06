package com.geflipfinder;

import lombok.Value;

/**
 * Market data for one item, joined from the wiki's mapping, latest and 1h endpoints.
 * Prices of 0 mean "no data".
 */
@Value
public class MarketItem
{
	int id;
	String name;
	boolean members;
	int buyLimit;
	/** Latest instant-buy price (what sellers can get). */
	int high;
	/** Latest instant-sell price (what buyers pay). */
	int low;
	/** Unix seconds of the latest high trade. */
	long highTime;
	/** Unix seconds of the latest low trade. */
	long lowTime;
	/** Average high price over the last hour. */
	int avgHigh1h;
	/** Average low price over the last hour. */
	int avgLow1h;
	/** Items traded at the high price in the last hour. */
	long highVolume1h;
	/** Items traded at the low price in the last hour. */
	long lowVolume1h;
}
