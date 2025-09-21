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
        select, input, button { margin-right: 8px; }
        .footer-row { font-weight: bold; background: #f9f9f9; }
        .actions { margin-top:10px; }
        .employee-name { font-weight:bold; margin-top: 10px; margin-bottom: 10px; }
    </style>
</head>
<body>
<div class="container">
    <header>
        <h1>Monthly Attendance Report</h1>
    </header>
      <div style="text-align:right; margin-bottom:10px;">
        <a href="attendance-location.html">GPS-Attendance</a> &nbsp;&nbsp;
        <a href="attendance.html">Attendance</a> &nbsp;&nbsp;
        <a href="edit-attendance.html">Edit-Attendance</a> &nbsp;&nbsp;
        <a href="#" id="logoutLink">Logout</a>
      </div>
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

        <!-- Employee Name -->
        <div id="empNameDiv" class="employee-name"></div>

        <!-- Table -->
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
                <td id="totalHours">0</td>
                <td>--</td>
                <td id="totalSalary">0</td>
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
const totalSalaryCell = document.getElementById("totalSalary");
const empNameDiv = document.getElementById("empNameDiv");

  // Logout link — server-side session logout endpoint
  document.getElementById("logoutLink").href = window.location.origin + "/EmployeeSystem/api/logout";

async function loadReport() {
    const empNo = document.getElementById("empNoInput").value.trim();
    const month = document.getElementById("monthSelect").value;
    const year  = document.getElementById("yearSelect").value;

    if (!empNo || !month || !year) {
        alert("Please enter Employee No, Month and Year");
        return;
    }

    const url = `/EmployeeSystem/api/attendance-report/${encodeURIComponent(empNo)}?month=${encodeURIComponent(month)}&year=${encodeURIComponent(year)}`;
    console.log("[UI] fetch URL:", url);

    try {
        const res = await fetch(url, { headers: { "X-API-KEY": "APIKEY123456789" } });
        const data = await res.json();
        console.log("[UI] response JSON:", data);

        if (!data || data.error) {
            tableBody.innerHTML = "<tr><td colspan='6'>No records found</td></tr>";
            totalHoursCell.textContent = "0";
            totalSalaryCell.textContent = "0";
            empNameDiv.textContent = "";
            return;
        }

        if (data.employee) {
            empNameDiv.textContent = `Employee: ${data.employee.first_name} ${data.employee.last_name}`;
        } else {
            empNameDiv.textContent = "";
        }

        if (Array.isArray(data.records) && data.records.length > 0) {
            renderReport(data.records, data.employee.salary_per_hour);
        } else {
            tableBody.innerHTML = "<tr><td colspan='6'>No records found</td></tr>";
            totalHoursCell.textContent = "0";
            totalSalaryCell.textContent = "0";
        }

    } catch (err) {
        console.error("Error loading report:", err);
        tableBody.innerHTML = "<tr><td colspan='6'>Error loading report</td></tr>";
    }
}

function renderReport(records, salaryPerHour) {
    tableBody.innerHTML = "";
    let totalHoursAccum = 0;
    let totalSalaryAccum = 0;

    records.forEach(rec => {
        const totalHours = Number(rec.total_hours) || 0;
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

document.getElementById("btnLoad").addEventListener("click", loadReport);
</script>
</body>
</html>
