package com.geflipfinder;

public enum SortOrder
{
	PROFIT("Profit per 4h"),
	MARGIN("Margin per item"),
	ROI("ROI %"),
	VOLUME("Volume 1h");

	private final String label;

	SortOrder(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
