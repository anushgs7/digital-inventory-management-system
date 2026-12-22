/*
 * Camera barcode scanning, shared by the billing, receive and product pages.
 *
 * Built on the html5-qrcode library. Browsers only allow camera access on HTTPS
 * pages (or on localhost).
 *
 * Usage:
 *   StockWiseScanner.attach({ button: 'id', view: 'id', onCode: (code, scanner) => {} });
 */
const StockWiseScanner = (() => {
    'use strict';

    // A code is reported once, and again only after it has been out of view this long.
    // Without this, holding a packet in front of the camera would add it many times.
    const REPEAT_GAP_MS = 1500;

    function attach({ button, view, onCode }) {
        const toggle = document.getElementById(button);
        const startLabel = toggle.textContent;
        let camera = null;
        let busy = false;
        let lastCode = null;
        let lastSeenAt = 0;

        const scanner = { stop };

        function handle(code) {
            const now = Date.now();
            const stillInView = code === lastCode && now - lastSeenAt < REPEAT_GAP_MS;
            lastCode = code;
            lastSeenAt = now;
            if (stillInView) {
                return;
            }
            if (navigator.vibrate) {
                navigator.vibrate(80);
            }
            onCode(code, scanner);
        }

        async function start() {
            if (!window.isSecureContext) {
                alert('The camera only works over HTTPS. Open this page with an https:// address, '
                    + 'or type the barcode instead.');
                return;
            }
            const formats = Html5QrcodeSupportedFormats;
            camera = new Html5Qrcode(view, {
                // The formats found on retail packets, plus QR.
                formatsToSupport: [formats.EAN_13, formats.EAN_8, formats.UPC_A, formats.UPC_E,
                    formats.CODE_128, formats.QR_CODE],
                // Uses the phone's built-in detector where there is one; it is faster.
                experimentalFeatures: { useBarCodeDetectorIfSupported: true },
                verbose: false
            });
            try {
                await camera.start(
                    { facingMode: 'environment' },     // the rear camera
                    {
                        fps: 10,
                        // A wide box suits long barcodes.
                        qrbox: (width, height) => ({
                            width: Math.floor(width * 0.85),
                            height: Math.floor(Math.min(height * 0.6, width * 0.5))
                        })
                    },
                    handle);
                toggle.textContent = 'Stop camera';
            } catch (error) {
                camera = null;
                alert('Could not open the camera. Allow camera access for this site and try again.\n\n'
                    + error);
            }
        }

        async function stop() {
            if (!camera) {
                return;
            }
            const current = camera;
            camera = null;
            toggle.textContent = startLabel;
            try {
                await current.stop();
                current.clear();
            } catch (error) {
                console.warn('Camera did not stop cleanly', error);
            }
        }

        toggle.addEventListener('click', async () => {
            if (busy) {
                return;             // ignore double taps while the camera is starting
            }
            busy = true;
            await (camera ? stop() : start());
            busy = false;
        });

        return scanner;
    }

    return { attach };
})();
