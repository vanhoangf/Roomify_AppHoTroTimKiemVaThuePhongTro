(() => {

    "use strict";


    // ============================================================
    // CHECK CHART.JS
    // ============================================================

    if (typeof Chart === "undefined") {
        console.error(
            "Chart.js chưa được tải."
        );

        return;
    }


    // ============================================================
    // READ JSON DATA
    // ============================================================

    function readJson(id) {

        const element =
            document.getElementById(id);


        if (!element) {
            return [];
        }


        try {

            const value =
                JSON.parse(
                    element.textContent
                );


            return Array.isArray(value)
                ? value
                : [];

        }
        catch (error) {

            console.error(
                `Không thể đọc dữ liệu chart: ${id}`,
                error
            );


            return [];
        }
    }


    const chartRange = document.querySelector(".statistics-page")?.dataset.chartRange ?? "30";

    const revenueData =
        readJson(
            "statisticsRevenueData"
        );


    const contractsData =
        readJson(
            "statisticsContractsData"
        );


    const usersData =
        readJson(
            "statisticsUsersData"
        );


    const roomsData =
        readJson(
            "statisticsRoomsData"
        );


    // Tổng hợp theo tháng chỉ khi người dùng chọn "Năm nay".
    // Không nội suy ngày trống và không sửa dữ liệu từ Backend.
    function prepareSeries(items, valueField) {
        const rows = items.map(item => ({
            date: String(item.date ?? item.Date ?? "").slice(0, 10),
            value: Number(item[valueField] ?? item[valueField[0].toUpperCase() + valueField.slice(1)] ?? 0)
        })).filter(item => /^\d{4}-\d{2}-\d{2}$/.test(item.date) && Number.isFinite(item.value));

        if (chartRange !== "year") {
            return rows.map(item => ({ ...item, label: formatDate(item.date), tooltip: formatFullDate(item.date) }));
        }

        const months = new Map();
        rows.forEach(item => {
            const key = item.date.slice(0, 7);
            months.set(key, (months.get(key) ?? 0) + item.value);
        });
        return [...months.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([key, value]) => ({
            date: key,
            value,
            label: key.slice(5, 7) + "/" + key.slice(0, 4),
            tooltip: "Tháng " + key.slice(5, 7) + "/" + key.slice(0, 4)
        }));
    }

    // ============================================================
    // FORMAT
    // ============================================================

    const numberFormatter =
        new Intl.NumberFormat(
            "vi-VN"
        );


    const currencyFormatter =
        new Intl.NumberFormat(
            "vi-VN",
            {
                maximumFractionDigits: 0
            }
        );


    function formatDate(value) {

        if (!value) {
            return "";
        }


        const parts =
            value
                .toString()
                .substring(0, 10)
                .split("-");


        if (parts.length !== 3) {
            return value;
        }


        return `${parts[2]}/${parts[1]}`;
    }


    function formatFullDate(value) {

        if (!value) {
            return "";
        }


        const parts =
            value
                .toString()
                .substring(0, 10)
                .split("-");


        if (parts.length !== 3) {
            return value;
        }


        return `${parts[2]}/${parts[1]}/${parts[0]}`;
    }


    // ============================================================
    // CHART DEFAULTS
    // ============================================================

    Chart.defaults.font.family =
        "Be Vietnam Pro, system-ui, -apple-system, sans-serif";


    Chart.defaults.color =
        "#C2D0E0";


    Chart.defaults.animation.duration =
        450;


    function getMaxTicks(
        length
    ) {

        if (length <= 7) {
            return 7;
        }


        if (length <= 30) {
            return 8;
        }


        if (length <= 90) {
            return 9;
        }


        return 10;
    }


    function commonScales(
        dataLength,
        valueFormatter = value =>
            numberFormatter.format(value)
    ) {

        return {

            x: {

                border: {
                    display: false
                },

                grid: {
                    display: false
                },

                ticks: {

                    color:
                        "#BAC9DA",

                    font: {
                        size: 9
                    },

                    maxRotation: 0,

                    autoSkip: true,

                    maxTicksLimit:
                        getMaxTicks(
                            dataLength
                        )
                }
            },


            y: {

                beginAtZero: true,

                border: {
                    display: false
                },

                grid: {
                    color:
                        "#36495C",

                    drawTicks:
                        false
                },

                ticks: {

                    color:
                        "#BAC9DA",

                    padding:
                        10,

                    font: {
                        size: 9
                    },

                    callback:
                        valueFormatter
                }
            }

        };
    }


    function commonPlugins(
        tooltipFormatter
    ) {

        return {

            legend: {
                display: false
            },


            tooltip: {

                displayColors:
                    false,

                padding:
                    10,

                titleFont: {
                    size: 10,
                    weight: "600"
                },

                bodyFont: {
                    size: 10
                },

                callbacks: {

                    title(items) {

                        if (!items.length) {
                            return "";
                        }


                        const rawDate =
                            items[0]
                                .chart
                                .$rawDates?.[
                            items[0].dataIndex
                            ];


                        return rawDate || "";
                    },


                    label(context) {

                        return tooltipFormatter(
                            context.parsed.y
                        );
                    }
                }
            }

        };
    }


    // ============================================================
    // REVENUE CHART
    // ============================================================

    function createRevenueChart() {

        const canvas =
            document.getElementById(
                "statisticsRevenueChart"
            );


        if (!canvas) {
            return;
        }


        const points = prepareSeries(revenueData, "amount");
        const labels = points.map(point => point.label);
        const values = points.map(point => point.value);
        const rawDates = points.map(point => point.tooltip);


        const chart =
            new Chart(
                canvas,
                {

                    type: "bar",


                    data: {

                        labels,

                        datasets: [
                            {
                                data: values,

                                backgroundColor: "#FF8736",
                                hoverBackgroundColor: "#FFAC74",
                                borderColor: "#FF8736",
                                borderWidth: 0,
                                borderRadius: 5,
                                borderSkipped: false,
                                maxBarThickness: 44,
                                categoryPercentage: 0.82,
                                barPercentage: 0.86
                            }
                        ]
                    },


                    options: {

                        responsive:
                            true,

                        maintainAspectRatio:
                            false,

                        interaction: {
                            intersect: false,
                            mode: "index"
                        },


                        plugins:
                            commonPlugins(
                                value =>
                                    `${currencyFormatter.format(value)} đ`
                            ),


                        scales:
                            commonScales(
                                values.length,
                                value => {

                                    const number =
                                        Number(value);


                                    if (number >= 1_000_000) {

                                        return `${(
                                            number
                                            / 1_000_000
                                        ).toLocaleString(
                                            "vi-VN",
                                            {
                                                maximumFractionDigits: 1
                                            }
                                        )} tr`;
                                    }


                                    if (number >= 1_000) {

                                        return `${(
                                            number
                                            / 1_000
                                        ).toLocaleString(
                                            "vi-VN",
                                            {
                                                maximumFractionDigits: 0
                                            }
                                        )}k`;
                                    }


                                    return numberFormatter
                                        .format(number);
                                }
                            )
                    }
                }
            );


        chart.$rawDates =
            rawDates;
    }


    // ============================================================
    // GENERIC COUNT CHART
    // ============================================================

    function createCountChart({
        canvasId,
        data,
        borderColor,
        backgroundColor,
        label
    }) {

        const canvas =
            document.getElementById(
                canvasId
            );


        if (!canvas) {
            return;
        }


        const points = prepareSeries(data, "count");
        const labels = points.map(point => point.label);
        const values = points.map(point => point.value);
        const rawDates = points.map(point => point.tooltip);


        const chart =
            new Chart(
                canvas,
                {

                    type: "bar",


                    data: {

                        labels,

                        datasets: [
                            {
                                data:
                                    values,

                                backgroundColor,

                                borderColor,

                                borderWidth:
                                    1,

                                borderRadius:
                                    5,

                                borderSkipped:
                                    false,

                                maxBarThickness:
                                    34,
                                categoryPercentage: 0.8,
                                barPercentage: 0.86
                            }
                        ]
                    },


                    options: {

                        responsive:
                            true,

                        maintainAspectRatio:
                            false,

                        interaction: {
                            intersect: false,
                            mode: "index"
                        },


                        plugins:
                            commonPlugins(
                                value =>
                                    `${label}: ${numberFormatter.format(value)}`
                            ),


                        scales: (() => {
                            const scales = commonScales(values.length, value => numberFormatter.format(value));
                            scales.y.ticks.stepSize = 1;
                            scales.y.ticks.precision = 0;
                            scales.y.suggestedMax = Math.max(1, ...values);
                            return scales;
                        })()
                    }
                }
            );


        chart.$rawDates =
            rawDates;
    }


    // ============================================================
    // CREATE
    // ============================================================

    createRevenueChart();


    createCountChart({

        canvasId:
            "statisticsContractsChart",

        data:
            contractsData,

        borderColor:
            "#1764df",

        backgroundColor:
            "#4A9DFF",

        label:
            "Hợp đồng"
    });


    createCountChart({

        canvasId:
            "statisticsUsersChart",

        data:
            usersData,

        borderColor:
            "#6656d8",

        backgroundColor:
            "#A18AFF",

        label:
            "Người dùng"
    });


    createCountChart({

        canvasId:
            "statisticsRoomsChart",

        data:
            roomsData,

        borderColor:
            "#16889a",

        backgroundColor:
            "#44CECA",

        label:
            "Phòng"
    });

})();