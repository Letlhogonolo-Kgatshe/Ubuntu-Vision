# Rendering the mockup images

`docs/mockups/` is made from the design canvas boards (`.dc.html` files) with headless Microsoft Edge:

1. Download the boards and the canvas runtime (`artifact-type/dc-runtime.js`) from the design artifact.
2. `python tools/render_boards.py <boards folder> <dc-runtime.js> <output folder>` renders every board at
   390 × 844 (2× pixel density). Each render uses its own throwaway Edge profile and only ends its own process
   if it hangs.
3. Copy the PNGs into the version folders and rebuild the `-overview.png` sheets (Pillow).
