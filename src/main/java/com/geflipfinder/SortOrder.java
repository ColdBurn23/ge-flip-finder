package com.geflipfinder;

public enum SortOrder
{
	PROFIT("Profit per 4h", "profit"),
	MARGIN("Margin per item", "margin"),
	ROI("ROI %", "ROI"),
	VOLUME("Volume 1h", "volume");

	private final String label;
	private final String shortLabel;

	SortOrder(String label, String shortLabel)
	{
		this.label = label;
		this.shortLabel = shortLabel;
	}

	/** Short form for the panel's summary line. */
	public String shortLabel()
	{
		return shortLabel;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
