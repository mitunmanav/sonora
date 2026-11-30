# Apply the screensaver cover-fit scale
Status: resolved

`ScreensaverView.SceneView.onDraw` calculates offsets using `fit` but draws
the unscaled bitmap. A sampled or portrait image can leave black space or
show the wrong crop. Exercise the real Canvas draw with small landscape and
portrait bitmaps, then apply the existing scale without allocating a larger
bitmap. Verify the regression on Android and inspect the TV screensaver.

## Outcome

The real Canvas checks failed on the Mi TV before the fix and pass afterward.
Landscape, portrait and mismatched landscape ratios also pass after resizing.
Canvas translation and scaling apply the existing fit without allocating a
larger bitmap. No artwork or scene feature was removed.
