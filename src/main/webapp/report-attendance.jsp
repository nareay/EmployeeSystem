<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Monthly Attendance Report - Zodiac Services</title>
    <link rel="stylesheet" href="css/style.css">
    <style>
        table { width: 100%; border-collapse: collapse; margin-top: 15px; }
        th, td { border:1px solid #ccc; padding:6px; text-align:center; }
        th { background:#eee; }
        input, select, button { margin-right: 8px; padding:4px; }
        .footer-row { font-weight: bold; background: #f9f9f9; }
        .actions { margin-top:10px; }
    </style>
</head>
<body>
<div class="container">
    <header>
        <h1>Zodiac Services Pvt Ltd - Admin</h1>
    </header>

    <div style="text-align:right; margin-bottom:10px;">
        <a href="admin.html">Back</a> &nbsp;&nbsp;
        <a href="<%= request.getContextPath() %>/api/logout">Logout</a>
    </div>

    <main class="card">
        <h2>Monthly Attendance Report</h2>

        <!-- Filters -->
        <form id="filterForm">
            <label>Employee No:</label>
            <input type="number" id="empNoInput" name="emp_no" required>

            <label>Month:</label>
            <select id="monthSelect" name="month">
                <% for(int m=1; m<=12; m++){ %>
                    <option value="<%=m%>"><%=m%></option>
                <% } %>
            </select>

            <label>Year:</label>
            <select id="yearSelect" name="year">
                <% for(int y=2023; y<=2030; y++){ %>
                    <option value="<%=y%>"><%=y%></option>
                <% } %>
            </select>

            <button type="button" id="btnLoad">Load Report</button>
        </form>

        <!-- Report table -->
        <table id="reportTable">
            <thead>
            <tr>
                <th>Date</th>
                <th>In Time</th>
                <th>Out Time</th>
                <th>Total Hours</th>
                <th>Hourly Rate</th>
                <th>Total Salary (Day)</th>
            </tr>
            </thead>
            <tbody></tbody>
            <tfoot>
            <tr class="footer-row">
                <td colspan="3">Monthly Totals</td>
                <td id="totalHours">0.00</td>
                <td>--</td>
                <td id="totalSalary">0.00</td>
            </tr>
            </tfoot>
        </table>

        <div class="actions">
            <button type="button" onclick="window.print()">🖨 Print</button>
            <button type="button" id="btnExportExcel">⬇ Export Excel</button>
            <button type="button" id="btnExportPDF">⬇ Export PDF</button>
        </div>
    </main>
</div>

<script>
    const empNoInput = document.getElementById("empNoInput");
    const monthSelect = document.getElementById("monthSelect");
    const yearSelect = document.getElementById("yearSelect");
    const tableBody = document.querySelector("#reportTable tbody");
    const totalHoursCell = document.getElementById("totalHours");
    const totalSalaryCell = document.getElementById("totalSalary");

    // Load report
    async function loadReport() {
        const empNo = empNoInput.value.trim();
        const month = monthSelect.value;
        const year = yearSelect.value;

        if (!empNo) { alert("Enter Employee Number"); return; }

        try {
            const res = await fetch(`/EmployeeSystem/api/attendance-report?emp_no=${empNo}&month=${month}&year=${year}`, {
                headers: { "X-API-KEY": "APIKEY123456789" }
            });

            const data = await res.json();

            if (Array.isArray(data) && data.length > 0) {
                renderReport(data);
            } else {
                tableBody.innerHTML = "<tr><td colspan='6'>No records found</td></tr>";
                totalHoursCell.textContent = "0.00";
                totalSalaryCell.textContent = "0.00";
            }
        } catch (err) {
            console.error("Error loading report:", err);
            tableBody.innerHTML = "<tr><td colspan='6'>Error fetching data</td></tr>";
            totalHoursCell.textContent = "0.00";
            totalSalaryCell.textContent = "0.00";
        }
    }

    // Render table rows
    function renderReport(records) {
        tableBody.innerHTML = "";
        let totalHoursAccum = 0, totalSalaryAccum = 0;

        records.forEach(rec => {
            const totalHours = Number(rec.total_hours) || 0;
            const salaryPerHour = Number(rec.salary_per_hour) || 0;
            const dailySalary = totalHours * salaryPerHour;

            totalHoursAccum += totalHours;
            totalSalaryAccum += dailySalary;

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${rec.attendance_date || ""}</td>
                <td>${rec.in_time || ""}</td>
                <td>${rec.out_time || ""}</td>
                <td>${totalHours.toFixed(2)}</td>
                <td>${salaryPerHour.toFixed(2)}</td>
                <td>${dailySalary.toFixed(2)}</td>
            `;
            tableBody.appendChild(tr);
        });

        totalHoursCell.textContent = totalHoursAccum.toFixed(2);
        totalSalaryCell.textContent = totalSalaryAccum.toFixed(2);
    }

    // Export CSV
    document.getElementById("btnExportExcel").addEventListener("click", () => {
        let csv = "Date,In Time,Out Time,Total Hours,Hourly Rate,Total Salary\n";
        document.querySelectorAll("#reportTable tbody tr").forEach(tr => {
            const cols = tr.querySelectorAll("td");
            const row = Array.from(cols).map(td => td.innerText).join(",");
            csv += row + "\n";
        });
        const blob = new Blob([csv], { type: "text/csv" });
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "attendance_report.csv";
        a.click();
    });

    // Export PDF
    document.getElementById("btnExportPDF").addEventListener("click", () => window.print());

    document.getElementById("btnLoad").addEventListener("click", loadReport);
</script>
</body>
</html>
