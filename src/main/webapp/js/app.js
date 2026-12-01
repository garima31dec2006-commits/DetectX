(function () {
    "use strict";

    // Theme persistence
    const savedTheme = localStorage.getItem("detectx-theme");
    if (savedTheme === "dark") {
        document.documentElement.setAttribute("data-theme", "dark");
    }

    const themeBtn = document.getElementById("themeToggle");
    if (themeBtn) {
        const syncLabel = () => {
            const isDark = document.documentElement.getAttribute("data-theme") === "dark";
            themeBtn.textContent = isDark ? "Light mode" : "Dark mode";
        };
        syncLabel();
        themeBtn.addEventListener("click", () => {
            const isDark = document.documentElement.getAttribute("data-theme") === "dark";
            const next = isDark ? "light" : "dark";
            document.documentElement.setAttribute("data-theme", next);
            localStorage.setItem("detectx-theme", next);
            syncLabel();
        });
    }

    // Risk meter dynamic width and threshold markers (CSP-safe without inline styles)
    document.querySelectorAll(".meter-fill[data-score]").forEach((el) => {
        const score = Math.max(0, Math.min(100, parseInt(el.dataset.score || "0", 10)));
        el.style.width = score + "%";
    });
    document.querySelectorAll(".meter-marker[data-pos]").forEach((el) => {
        const pos = Math.max(0, Math.min(100, parseInt(el.dataset.pos || "0", 10)));
        el.style.left = pos + "%";
    });

    // Quick demo-fill presets on user transaction form
    document.querySelectorAll(".preset-btn").forEach((btn) => {
        btn.addEventListener("click", () => {
            const amt = document.getElementById("amount");
            const pm = document.getElementById("paymentMethod");
            const loc = document.getElementById("location");
            if (amt && btn.dataset.presetAmount) amt.value = btn.dataset.presetAmount;
            if (pm && btn.dataset.presetMethod) pm.value = btn.dataset.presetMethod;
            if (loc && btn.dataset.presetLocation) {
                for (const opt of loc.options) {
                    if (opt.value === btn.dataset.presetLocation) {
                        loc.value = opt.value;
                        break;
                    }
                }
            }
        });
    });

    // Double-submit guard
    document.querySelectorAll("form[data-guard-submit='true']").forEach((form) => {
        form.addEventListener("submit", () => {
            const btn = form.querySelector("button[type='submit']");
            if (btn) {
                btn.disabled = true;
                btn.dataset.origText = btn.textContent;
                btn.textContent = "Processing...";
            }
        });
    });

    // Confirmation prompts
    document.querySelectorAll("form[data-confirm]").forEach((form) => {
        form.addEventListener("submit", (e) => {
            const msg = form.getAttribute("data-confirm");
            if (msg && !window.confirm(msg)) {
                e.preventDefault();
            }
        });
    });

    // Live threshold preview on admin settings form
    const checkInput = document.getElementById("check");
    const reviewInput = document.getElementById("review");
    const thresholdPreview = document.getElementById("thresholdPreview");
    if (checkInput && reviewInput && thresholdPreview) {
        const updatePreview = () => {
            const c = parseInt(checkInput.value || "30", 10);
            const r = parseInt(reviewInput.value || "60", 10);
            if (isNaN(c) || isNaN(r) || c < 1 || r > 100 || r <= c) {
                thresholdPreview.textContent = "Invalid range: require 1 <= CHECK < REVIEW <= 100.";
                thresholdPreview.className = "muted error-text";
            } else {
                thresholdPreview.textContent =
                    "APPROVED: 0–" + (c - 1) + " · CHECK: " + c + "–" + (r - 1) + " · REVIEW: " + r + "–100";
                thresholdPreview.className = "muted";
            }
        };
        checkInput.addEventListener("input", updatePreview);
        reviewInput.addEventListener("input", updatePreview);
        updatePreview();
    }

    // Dismissible alerts
    document.querySelectorAll(".alert").forEach((alertEl) => {
        const closeBtn = document.createElement("button");
        closeBtn.type = "button";
        closeBtn.className = "alert-close";
        closeBtn.setAttribute("aria-label", "Dismiss message");
        closeBtn.textContent = "×";
        closeBtn.addEventListener("click", () => alertEl.remove());
        alertEl.appendChild(closeBtn);
    });
})();
