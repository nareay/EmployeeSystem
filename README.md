# EmployeeSystem

EmployeeSystem is a Java Servlet–based web application for managing employees and tracking attendance.  
It provides a RESTful API for authentication, employee management, and attendance, along with simple HTML/JSP pages for user interaction.

---

## 🚀 Features
- User authentication:
  - Login & Logout (`LoginServlet`, `LogoutServlet`)
  - Session-based access
- Employee management (`EmployeeServlet`):
  - Create, view, update, delete employees
- Attendance management (`AttendanceServlet`):
  - Mark employee attendance
  - View attendance records
- Admin dashboard (`admin.html`)
- JSP integration (`details.jsp`)
- RESTful API endpoints returning JSON
- Database integration (MySQL / MS Access, configurable)
- Postman collection for automated API testing

---

## 🛠️ Tech Stack
- Java Servlets (Tomcat)
- JSP
- JDBC (MySQL or MS Access)
- HTML, CSS, JavaScript (frontend)
- Postman (for API testing)

---

## 📂 Project Structure


EmployeeSystem/
├── src/
│ └── com/zodiac/servlet/ # Java Servlets
│ ├── EmployeeServlet.java
│ ├── AttendanceServlet.java
│ ├── LoginServlet.java
│ ├── LogoutServlet.java
│ └── AdminServlet.java
├── WebApp/
│ ├── index.html # Login page
│ ├── admin.html # Admin dashboard
│ ├── attendance.html # Attendance management
│ ├── details.jsp # Employee details form
│ └── css/ # Styles
├── web.xml # Servlet mappings
├── pom.xml (if Maven) / build.xml (if Ant)
└── README.md


---

## 🔗 API Endpoints

### 1️⃣ Authentication (Login/Logout)
Base URL:  
`http://localhost:8888/EmployeeSystem/api/auth`

| Method | Endpoint         | Description             | Request Body (JSON)                          | Response Example (JSON) |
|--------|------------------|-------------------------|----------------------------------------------|--------------------------|
| POST   | `/login`         | User login              | `{ "email": "admin@zodiac.com", "password": "admin123" }` | `{ "status": "success", "message": "Login successful" }` |
| POST   | `/logout`        | User logout             | *(none)*                                     | `{ "status": "success", "message": "Logged out" }` |

---

### 2️⃣ Employee Management
Base URL:  
`http://localhost:8888/EmployeeSystem/api/employees`

| Method | Endpoint                  | Description                |
|--------|----------------------------|----------------------------|
| GET    | `/api/employees`           | Get all employees          |
| GET    | `/api/employees/{id}`      | Get employee by ID         |
| POST   | `/api/employees`           | Create new employee        |
| PUT    | `/api/employees/{id}`      | Update employee by ID      |
| DELETE | `/api/employees/{id}`      | Delete employee by ID      |

---

### 3️⃣ Attendance Management
Base URL:  
`http://localhost:8888/EmployeeSystem/api/attendance`

| Method | Endpoint                        | Description                       | Request Body (JSON)                                   |
|--------|----------------------------------|-----------------------------------|-------------------------------------------------------|
| GET    | `/api/attendance`               | Get all attendance records        | *(none)*                                              |
| GET    | `/api/attendance/{id}`          | Get attendance by employee ID     | *(none)*                                              |
| POST   | `/api/attendance`               | Mark attendance for an employee   | `{ "emp_no": 101, "date": "2025-09-11", "status": "Present" }` |
| PUT    | `/api/attendance/{id}`          | Update attendance record          | `{ "status": "Absent" }`                              |

---

## 🧪 Testing with Postman
A Postman collection is provided to test all endpoints:

1. Import `EmployeeSystem.postman_collection.json`
2. Set the base URL variable (e.g., `http://localhost:8888/EmployeeSystem`)
3. Run the collection with the Collection Runner for full workflow tests:
   - Login → Employee CRUD → Attendance → Logout

---

## ⚙️ Setup & Deployment
1. Clone the repository:
   ```bash
   git clone https://github.com/<your-username>/EmployeeSystem.git
   cd EmployeeSystem


Configure your database in DBConfig.java

Build and deploy to Apache Tomcat:

If using WAR: place EmployeeSystem.war into tomcat/webapps/

Restart Tomcat

Access the app:

Login page: http://localhost:8888/EmployeeSystem/index.html

API: http://localhost:8888/EmployeeSystem/api/
