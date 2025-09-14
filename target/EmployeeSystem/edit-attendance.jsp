<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ page import="java.util.*" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Edit Attendance - Zodiac Services</title>
    <link rel="stylesheet" href="css/style.css">
    <style>
        table { width: 100%; border-collapse: collapse; margin-top: 15px; }
        th, td { border:1px solid #ccc; padding:6px; text-align:center; }
        th { background:#eee; }
        input[type="time"] { width: 90px; }
        input[type="number"] { width: 60px; }
        select { width: 150px; }
        .btn { padding:4px 8px; cursor:pointer; margin-right:4px; }
        .actions { margin-top:10px; }
    </style>
</head>
<body>
<div class="container">
    <header>
        <h1>Zodiac Services Pvt Ltd - Admin</h1>
    </header>

    <div style="text-align:right; margin-bottom:10px;">
        <a href="admin.html">Back</a>
        &nbsp;&nbsp;
        <a href="<%= request.getContextPath() %>/api/logout">Logout</a>
    </div>

    <main class="card">
        <h2>Edit Attendance</h2>

        <!-- Employee select + Month/Year filters -->
        <form id="filterForm">
            <label>Employee:</label>
            <select id="empSelect" name="emp_no" required>
                <option value="">-- Select Employee --</option>
            </select>

            <label>Month:</label>
            <select id="monthSelect" name="month">
                <c:forEach var="m" begin="1" end="12">
                    <option value="${m}">${m}</option>
                </c:forEach>
            </select>

            <label>Year:</label>
            <select id="yearSelect" name="year">
                <c:forEach var="y" begin="2023" end="2030">
                    <option value="${y}">${y}</option>
                </c:forEach>
            </select>

            <button type="button" id="btnLoad">Load Records</button>
        </form>

        <!-- Attendance table -->
        <table id="attendanceTable">
            <thead>
            <tr>
                <th>Date</th>
                <th>In Time</th>
                <th>Out Time</th>
                <th>Total Hours</th>
                <th>Actions</th>
            </tr>
            </thead>
            <tbody></tbody>
        </table>

        <div class="actions">
            <button type="button" id="btnSaveAll">Save All Changes</button>
        </div>
    </main>
</div>

<script>
    const empSelect = document.getElementById("empSelect");
    const tableBody = document.querySelector("#attendanceTable tbody");
    const btnLoad = document.getElementById("btnLoad");
    const btnSaveAll = document.getElementById("btnSaveAll");

    let records = [];

    // Load employees for dropdown
    async function loadEmployees() {
        const res = await fetch("/EmployeeSystem/api/employees");
        const data = await res.json();
        empSelect.innerHTML = `<option value="">-- Select Employee --</option>`;
        data.forEach(emp => {
            const opt = document.createElement("option");
            opt.value = emp.emp_no;
            opt.textContent = emp.first_name + " " + emp.last_name + " (" + emp.emp_no + ")";
            empSelect.appendChild(opt);
        });
    }

    // Load attendance records for selected employee + month/year
    async function loadAttendance() {
        const empNo = empSelect.value;
        const month = monthSelect.value;
        const year = yearSelect.value;
        if (!empNo) {
            alert("Select an employee");
            return;
        }

        const res = await fetch(`/EmployeeSystem/api/attendance/${empNo}?month=${month}&year=${year}`);
        const data = await res.json();
        records = data;
        renderTable();
    }

    // Render table rows
    function renderTable() {
        tableBody.innerHTML = "";
        records.forEach((a, idx) => {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>${a.attendance_date}</td>
                <td><input type="time" value="${a.in_time ? a.in_time.substring(0,5) : ''}" data-idx="${idx}" class="in_time"/></td>
                <td><input type="time" value="${a.out_time ? a.out_time.substring(0,5) : ''}" data-idx="${idx}" class="out_time"/></td>
                <td><input type="number" step="0.01" readonly value="${a.total_hours}" class="total_hours"/></td>
                <td><button type="button" class="btn btn-update" data-idx="${idx}">Update</button></td>
            `;
            tableBody.appendChild(tr);
        });

        // Add event listeners to recalc total_hours
        tableBody.querySelectorAll(".in_time, .out_time").forEach(inp => {
            inp.addEventListener("change", e => {
                const idx = e.target.dataset.idx;
                const inVal = tableBody.querySelector(`.in_time[data-idx="${idx}"]`).value;
                const outVal = tableBody.querySelector(`.out_time[data-idx="${idx}"]`).value;
                if (inVal && outVal) {
                    const inTime = new Date(`1970-01-01T${inVal}:00`);
                    const outTime = new Date(`1970-01-01T${outVal}:00`);
                    let diff = (outTime - inTime)/3600000;
                    if (diff < 0) diff += 24;
                    tableBody.querySelector(`.total_hours[data-idx="${idx}"]`).value = diff.toFixed(2);
                }
            });
        });

        // Individual Update buttons
        tableBody.querySelectorAll(".btn-update").forEach(btn => {
            btn.addEventListener("click", async e => {
                const idx = e.target.dataset.idx;
                const rec = records[idx];
                const inVal = tableBody.querySelector(`.in_time[data-idx="${idx}"]`).value;
                const outVal = tableBody.querySelector(`.out_time[data-idx="${idx}"]`).value;
                const totalVal = tableBody.querySelector(`.total_hours[data-idx="${idx}"]`).value;

                const payload = {
                    in_time: inVal,
                    out_time: outVal,
                    total_hours: parseFloat(totalVal)
                };

                const res = await fetch(`/EmployeeSystem/api/attendance/${rec.emp_no}/${rec.attendance_date}`, {
                    method: "PUT",
                    headers: {"Content-Type": "application/json"},
                    body: JSON.stringify(payload)
                });
                const data = await res.json();
                alert(data.message || data.error || "Updated");
            });
        });
    }

    // Save all button
    btnSaveAll.addEventListener("click", async () => {
        for(let idx=0; idx<records.length; idx++){
            const rec = records[idx];
            const inVal = tableBody.querySelector(`.in_time[data-idx="${idx}"]`).value;
            const outVal = tableBody.querySelector(`.out_time[data-idx="${idx}"]`).value;
            const totalVal = tableBody.querySelector(`.total_hours[data-idx="${idx}"]`).value;

            const payload = {
                in_time: inVal,
                out_time: outVal,
                total_hours: parseFloat(totalVal)
            };

            await fetch(`/EmployeeSystem/api/attendance/${rec.emp_no}/${rec.attendance_date}`, {
                method: "PUT",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify(payload)
            });
        }
        alert("All changes saved!");
    });

    // Filter button
    btnLoad.addEventListener("click", loadAttendance);

    // Initialize
    loadEmployees();
</script>
</body>
</html>
