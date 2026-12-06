# GE Flip Finder

A RuneLite side panel that ranks Grand Exchange flips by expected profit after the 2% GE tax,
using the OSRS Wiki real-time prices API.

It only shows information. It never places, changes or cancels offers; you type every offer yourself.

## Using it

1. Open the plugin's settings and turn on **Fetch live prices**. This downloads public price data
   from prices.runescape.wiki once a minute, which sends your IP address to the wiki's servers.
2. Open the coin icon in the sidebar. Each row shows the price to buy at, the price to sell at,
   the margin after tax, ROI, a suggested quantity and the expected profit per 4-hour buy-limit window.
3. Hover a row for details; click it to open that item's wiki price page.

Filters (budget, sort order, minimum volume, maximum price, free-to-play only, price age,
spike limit, fill share) are in the plugin settings.

The suggested quantity assumes you can fill a share of the hourly volume ("fill share", default 10%).
That is an estimate: prices move fast, so check the live price before placing an offer.

Price data: [OSRS Wiki real-time prices](https://oldschool.runescape.wiki/w/RuneScape:Real-time_Prices).
