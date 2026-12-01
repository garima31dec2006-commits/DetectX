(function () {
    "use strict";

    const container = document.getElementById("adminCharts");
    if (!container || typeof Chart === "undefined") {
        return;
    }

    const statsUrl = container.getAttribute("data-stats-url");
    if (!statsUrl) {
        return;
    }

    fetch(statsUrl, { credentials: "same-origin" })
        .then((res) => {
            if (!res.ok) throw new Error("Stats load failed");
            return res.json();
        })
        .then((data) => {
            renderTrendChart(data.daily || []);
            renderDecisionChart(data.decisions || {});
            renderMethodChart(data.paymentMethods || []);
        })
        .catch(() => {
            container.innerHTML = "<p class='muted'>Unable to load chart telemetry.</p>";
        });

    function renderTrendChart(daily) {
        const ctx = document.getElementById("trendChart");
        if (!ctx) return;
        new Chart(ctx, {
            type: "line",
            data: {
                labels: daily.map((d) => d.date.slice(5)),
                datasets: [
                    {
                        label: "Total",
                        data: daily.map((d) => d.total),
                        borderColor: "#1769e0",
                        backgroundColor: "rgba(23, 105, 224, 0.12)",
                        fill: true,
                        tension: 0.3
                    },
                    {
                        label: "Flagged",
                        data: daily.map((d) => d.flagged),
                        borderColor: "#ef4444",
                        backgroundColor: "rgba(239, 68, 68, 0.12)",
                        fill: true,
                        tension: 0.3
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: "bottom" } },
                scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
            }
        });
    }

    function renderDecisionChart(decisions) {
        const ctx = document.getElementById("decisionChart");
        if (!ctx) return;
        new Chart(ctx, {
            type: "doughnut",
            data: {
                labels: ["APPROVED", "CHECK", "REVIEW"],
                datasets: [{
                    data: [decisions.APPROVED || 0, decisions.CHECK || 0, decisions.REVIEW || 0],
                    backgroundColor: ["#10b981", "#f59e0b", "#ef4444"],
                    borderWidth: 0
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: "bottom" } }
            }
        });
    }

    function renderMethodChart(methods) {
        const ctx = document.getElementById("methodChart");
        if (!ctx) return;
        new Chart(ctx, {
            type: "bar",
            data: {
                labels: methods.map((m) => m.method),
                datasets: [
                    {
                        label: "Avg Risk Score",
                        data: methods.map((m) => m.avgRisk),
                        backgroundColor: "#3b82f6"
                    },
                    {
                        label: "Flagged Count",
                        data: methods.map((m) => m.flagged),
                        backgroundColor: "#f59e0b"
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: "bottom" } },
                scales: { y: { beginAtZero: true } }
            }
        });
    }
})();
