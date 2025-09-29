<%@ page contentType="text/html;charset=UTF-8" language="java" isELIgnored="true" %>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Monthly Attendance Report</title>
    <link rel="stylesheet" href="css/style.css">
    <style>
        table { width: 100%; border-collapse: collapse; margin-top: 15px; }
        th, td { border:1px solid #ccc; padding:6px; text-align:center; }
        th { background:#eee; }
        select, button { margin-right: 8px; }
        .footer-row { font-weight: bold; background: #f9f9f9; }
        .actions { margin-top:10px; }
    </style>
</head>
<body>
<div class="container">
    <header>
        <h1>Monthly Attendance Report</h1>
    </header>

    <main class="card">
        <!-- Filters -->
        <form id="filterForm">
            <label>Employee No:</label>
            <input type="number" id="empNoInput" min="1" required>

            <label>Month:</label>
            <select id="monthSelect">
                <option value="1">1</option><option value="2">2</option>
                <option value="3">3</option><option value="4">4</option>
                <option value="5">5</option><option value="6">6</option>
                <option value="7">7</option><option value="8">8</option>
                <option value="9">9</option><option value="10">10</option>
                <option value="11">11</option><option value="12">12</option>
            </select>

            <label>Year:</label>
            <select id="yearSelect">
                <option value="2023">2023</option><option value="2024">2024</option>
                <option value="2025">2025</option><option value="2026">2026</option>
                <option value="2027">2027</option><option value="2028">2028</option>
                <option value="2029">2029</option><option value="2030">2030</option>
            </select>

            <button type="button" id="btnLoad">Load Report</button>
        </form>

        <!-- Table -->
        <table id="reportTable">
            <thead>
            <tr>
                <th>Date</th>
                <th>In Time</th>
                <th>Out Time</th>
                <th>Total Hours</th>
            </tr>
            </thead>
            <tbody></tbody>
            <tfoot>
            <tr class="footer-row">
                <td colspan="3">Monthly Total Hours</td>
                <td id="totalHours">0</td>
            </tr>
            </tfoot>
        </table>

        <div class="actions">
            <button type="button" onclick="window.print()">🖨 Print</button>
        </div>
    </main>
</div>

<script>
    const tableBody = document.querySelector("#reportTable tbody");
    const totalHoursCell = document.getElementById("totalHours");

    async function loadReport() {
        const empNo = document.getElementById("empNoInput").value.trim();
        const month = document.getElementById("monthSelect").value;
        const year  = document.getElementById("yearSelect").value;

        if (!empNo || !month || !year) {
            alert("Please enter Employee No, Month and Year");
            return;
        }

        const url = `/EmployeeSystem/api/dummy-report/${encodeURIComponent(empNo)}?month=${encodeURIComponent(month)}&year=${encodeURIComponent(year)}`;
        console.log("[UI] fetch URL:", url);

        try {
            const res = await fetch(url, { headers: { "X-API-KEY": "APIKEY123456789" } });
            console.log("[UI] fetch status:", res.status);

            const data = await res.json();
            console.log("[UI] response JSON:", data);

            if (Array.isArray(data) && data.length > 0) {
                renderReport(data);
            } else {
                tableBody.innerHTML = "<tr><td colspan='4'>No records found</td></tr>";
                totalHoursCell.textContent = "0.00";
            }
        } catch (err) {
            console.error("Error loading report:", err);
            tableBody.innerHTML = "<tr><td colspan='4'>Error loading report</td></tr>";
        }
    }

    function renderReport(records) {
        tableBody.innerHTML = "";
        let totalHoursAccum = 0;

        records.forEach(rec => {
            const totalHours = Number(rec.total_hours) || 0;
            totalHoursAccum += totalHours;

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${rec.attendance_date || ""}</td>
                <td>${rec.in_time || ""}</td>
                <td>${rec.out_time || ""}</td>
                <td>${totalHours.toFixed(2)}</td>
            `;
            tableBody.appendChild(tr);
        });

        totalHoursCell.textContent = totalHoursAccum.toFixed(2);
    }

    // Button click handler
    document.getElementById("btnLoad").addEventListener("click", loadReport);

    // Debug: preload default month/year
    window.addEventListener("DOMContentLoaded", () => {
        const monthSelect = document.getElementById("monthSelect");
        const yearSelect  = document.getElementById("yearSelect");

        // Fill month dropdown 1..12
        if (monthSelect && monthSelect.options.length === 0) {
            for (let m = 1; m <= 12; m++) {
                const opt = document.createElement("option");
                opt.value = m;
                opt.textContent = m;
                if (m === (new Date().getMonth() + 1)) opt.selected = true;
                monthSelect.appendChild(opt);
            }
        }

        // Fill year dropdown (e.g., 2020..2030)
        if (yearSelect && yearSelect.options.length === 0) {
            const currentYear = new Date().getFullYear();
            for (let y = currentYear - 5; y <= currentYear + 5; y++) {
                const opt = document.createElement("option");
                opt.value = y;
                opt.textContent = y;
                if (y === currentYear) opt.selected = true;
                yearSelect.appendChild(opt);
            }
        }
    });
</script>

</body>
</html>
