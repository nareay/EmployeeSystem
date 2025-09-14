<%@ page session="true" isELIgnored="true" %>
<%
    String empNo = (String) session.getAttribute("emp_no");
    if (empNo == null) {
        response.sendRedirect("index.html");
        return;
    }
%>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <title>Employee Details - Zodiac Services</title>
  <link rel="stylesheet" href="css/style.css">
</head>
<body>
  <div class="container">
    <header><h1>Zodiac Services Pvt Ltd</h1></header>
    <div style="text-align:right; margin-bottom:10px;">
    <a href="index.html">Back</a>&nbsp;&nbsp;&nbsp <a href="change-password.html">Change Password</a>&nbsp;&nbsp;&nbsp
      <a href="<%= request.getContextPath() %>/api/logout">Logout</a>
    </div>
    <main class="card">
      <h2>Employee Details</h2>
      <form id="detailsForm">
        <label>Employee Number</label>
        <input type="text" id="emp_no" name="emp_no" value="<%= empNo %>" readonly>

        <label>First Name</label>
        <input type="text" id="first_name" name="first_name">

        <label>Last Name</label>
        <input type="text" id="last_name" name="last_name">

        <label>Gender</label>
        <select id="gender" name="gender">
          <option>Male</option>
          <option>Female</option>
          <option>Other</option>
        </select>

        <label>Permanent Address</label>
        <textarea id="permanent_address" name="permanent_address"></textarea>

        <label>Temporary Address</label>
        <textarea id="temporary_address" name="temporary_address"></textarea>

        <label>Aadhar Number</label>
        <input type="text" id="aadhar_no" name="aadhar_no">

        <label>Skillset</label>
        <input type="text" id="skillset" name="skillset">

        <label>Designation / Role</label>
        <input type="text" id="designation" name="designation">

        <label>Salary per Hour</label>
        <input type="number" step="0.01" id="salary_per_hour" name="salary_per_hour">

        <label>Employment Type</label>
        <select id="employment_type" name="employment_type">
          <option>regular</option>
          <option>contract</option>
        </select>

        <label>Comments</label>
        <textarea id="comments" name="comments"></textarea>

        <div class="actions" style="margin-top:10px;">
          <button type="submit">Save</button>
        </div>
      </form>
      <br/>
      <a href="index.html">Back</a>&nbsp;&nbsp;&nbsp <a href="change-password.html">Change Password</a>
    </main>
  </div>

<script>
  const empId = document.getElementById("emp_no").value;
  const form = document.getElementById("detailsForm");

  // Safe base URL (context path from JSP)
  const baseUrl = "<%= request.getContextPath() %>/api/employees";
  console.log("API Base URL:", baseUrl);

  async function loadEmployee() {
    try {
      const url = `${baseUrl}/${encodeURIComponent(empId)}`;
      console.log("Fetching:", url);

      const res = await fetch(url);
      const text = await res.text();
      console.log("Raw response:", text);

      if (!res.ok) throw new Error("Failed to fetch employee");

      const emp = JSON.parse(text);
      for (let key in emp) {
        if (document.getElementById(key)) {
          document.getElementById(key).value = emp[key] || "";
        }
      }
    } catch (e) {
      alert("Error loading employee: " + e.message);
    }
  }

  form.addEventListener("submit", async e => {
    e.preventDefault();
    const payload = {};
    [...form.elements].forEach(el => {
      if (el.name) payload[el.name] = el.value;
    });

    try {
      const url = `${baseUrl}/${encodeURIComponent(empId)}`;
      console.log("Saving to:", url, payload);

      const res = await fetch(url, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });

      const text = await res.text();
      console.log("Raw PUT response:", text);

      const data = JSON.parse(text);
      alert(data.message || data.error);
    } catch (e) {
      alert("Error saving employee: " + e.message);
    }
  });

  loadEmployee();
</script>

</body>
</html>
