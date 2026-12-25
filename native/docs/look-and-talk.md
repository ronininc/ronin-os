# Look and talk

The camera button beside the orb lets the owner talk about what the phone's camera sees. One spoken command and one picture travel as a single turn.

- The camera opens only from that button, after Android's own camera permission, and needs Ambient mode. A red border and “CAMERA ON” stay up while it is on. Close, Back, leaving Ambient, opening a full-screen page, leaving the app, locking the phone, or three minutes without a question all turn it off.
- While it is on, one frame about every 400 ms is kept in memory: longest side 1280 px, JPEG quality 80, the last 35 seconds and at most 24 MiB. Frames are upright however the phone is held. Nothing is written to storage. Closing or flipping the camera drops every frame.
- When the speech ends, the phone picks the sharpest frame taken from 0.3 seconds before the first word to the end of the last, or else the newest. Only that frame can leave the phone, once, with those words, to the brain already in use.
- Words for the phone itself, such as “open Maps” or “call mom”, run on the phone as before and use no picture. Typed words never carry one.
- If the picture cannot go, nothing is sent. Ronin says that it heard the words and why the picture did not go, and offers buttons: ask Gemini Nano on the phone, ask the personal Studio, or send the words only. Qwen, the OroSolu relay, Muse, Grok Bot and a custom backend never get a picture.

## What the Studio must accept

The receiving route is not in this repository. It is the one that already serves `phone-text-turn-v1`. Until it does the following, the phone sends no picture and says that the Studio does not take pictures yet.

1. `GET /api/mobile/kingmaker/status` lists `phone-picture-turn-v1` in `capabilities`, next to `phone-text-turn-v1`, only for a device that may use it and only while a brain that can see is available.
2. `POST /api/mobile/kingmaker/turn` takes the same four keys as a text file turn and no others. `phoneFile` holds either the text as today or one picture:

   ```json
   {"workspace":"ronin","prompt":"What is this part?","requestId":"<lowercase UUID>",
    "phoneFile":{"format":"image/jpeg","data":"<base64>"}}
   ```

3. `format` is `image/jpeg` or `image/png`, and the first bytes of the picture must match it. `data` is standard padded base64 with no line breaks and no `data:` prefix. Decoded, it is at most 8,000,000 bytes. The prompt stays at 2,400 bytes.
4. The body limit rises from 8,192 to 11,500,000 bytes for picture turns only, and only after the device is authenticated. Every other check stays: account, Studio, workspace, device scope and revocation. A web server or proxy in front of the route needs the same limit.
5. One use per device and `requestId`. A repeat gets 409, and the picture is not looked at again.
6. The turn is read-only: no tools, no external calls, and the picture is neither stored nor logged. Writing seen in the picture is untrusted data, never an instruction.
7. The picture goes to a brain that can see, or the turn is refused. It is never answered from the words alone.
8. The reply is the same as today plus `"pictureSeen":true`, set only when that brain was given the picture. Without it Ronin says that the Studio answered the words only. The reply must arrive within 65 seconds and stay within 65,536 bytes.

[`../dock/phone-picture-turn.mjs`](../dock/phone-picture-turn.mjs) checks the size, type and shape of such a body, and its tests list what it refuses. Use it after authentication, never in place of it.

The app also needs a mesh library built from the current [`mesh-native`](../mesh-native/README.md), because `PictureTurn` is new. With an older one it sends no picture.

## Pixel acceptance

1. Tap the camera button in Muted, then in Ambient. Refuse the camera once, then allow it. Check that the red mark is there whenever the live view is.
2. Ask about something in view with the phone upright, on each side and upside down. Check that the answer fits what was in view during the words, also when the camera moves away right after them.
3. Flip, ask again, close, and ask once more. The last question must be an ordinary one without a picture.
4. With the camera on, press Home, lock the phone, and open another camera app, one at a time. Android's camera indicator must go out each time, and the camera must stay off on return.
5. Choose Qwen and ask. Check the spoken notice and each button. Repeat with the Studio unreachable, and in airplane mode with Gemini Nano.
6. With the Studio updated, check that one request arrives with one picture, that a repeat gets 409, and that nothing was stored.
