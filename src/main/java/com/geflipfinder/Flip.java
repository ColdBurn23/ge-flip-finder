package com.geflipfinder;

import lombok.Value;

/**
 * One ranked flip suggestion. All prices are in coins, per item.
 */
@Value
public class Flip
{
	int itemId;
	String name;
	boolean members;
	/** Place the buy offer here (1gp over the latest instant-sell price). */
	int buyAt;
	/** Place the sell offer here (1gp under the latest instant-buy price). */
	int sellAt;
	/** GE tax taken from one item sold at sellAt. */
	int tax;
	/** sellAt - tax - buyAt. */
	int margin;
	/** margin / buyAt, as a percentage. */
	double roiPercent;
	/** GE buy limit per 4 hours; 0 if unknown. */
	int buyLimit;
	/** Items traded in the last hour, both sides together. */
	long volume1h;
	/** Suggested quantity per 4-hour buy-limit window. */
	int quantity;
	/** quantity * margin. */
	long profit;
	/** Age in minutes of the older of the two latest prices. */
	int ageMinutes;
	/** How far the latest prices sit from the 1h averages, as a percentage. */
	double spikePercent;
}
