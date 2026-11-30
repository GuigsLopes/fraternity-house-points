# Fraternity House Points Tracker

A Java web application designed to help fraternity members track activities, earn points, and compete on a live house leaderboard.

## The Problem

Tracking fraternity house points manually can become confusing and disorganized, making it difficult to keep track of everyone's points. This project makes the process easier by providing one web portal where members can submit activities, officers can approve them, and everyone can view updated rankings.

## How It Works

The application runs a local web server using Java's built-in HttpServer (Main.java). When a user opens the site, WebController routes HTTP requests and SessionManager verifies login state using HttpOnly session cookies. All account credentials and activity submissions are stored in pipe-delimited flat text files (users.txt and activities.txt) managed by Database.java.

- **Member Accounts & Sessions:** Members register and log in on /login, receiving an HttpOnly session cookie.
- **Activity Submissions:** Members submit completed activities with a description and point value on /dashboard, which saves them as PENDING.
- **Admin Approval:** Officer accounts review pending requests on /dashboard and click Approve to update the status to APPROVED.
- **Live Leaderboard:** The dashboard automatically totals all APPROVED points per member and ranks them in real time.

![System Diagram](diagram.png)

## Tech Stack

- **Language:** Java (JDK 17+)
- **Libraries & APIs:** Java Standard Library (HttpServer, java.nio.file, java.util.UUID) with zero external dependencies
- **Frontend:** HTML & CSS templates (login.html, dashboard.html)
- **Data Storage:** Pipe-delimited flat text files (users.txt and activities.txt)
- **Version Control:** Git and GitHub

## Setup & How to Run

### Prerequisites
- Java Development Kit (JDK) 17 or higher
- Git

### Running the Application
1. Clone the repository:
   ```bash
   git clone [https://github.com/GuigsLopes/fraternity-house-points.git](https://github.com/GuigsLopes/fraternity-house-points.git)
   cd fraternity-house-points
   ```

2. Compile all Java files:
   ```bash
   javac *.java
   ```

3. Start the server:
   ```bash
   java Main
   ```

4. Open the application in your browser at http://localhost:8080

### Example Run (Input & Output)

**1. Terminal Output on Startup:**
```text
$ java Main
Server running at http://localhost:8080
```
On first run, Database automatically creates users.txt with a default admin account (admin / admin123) and an empty activities.txt file.

**2. Example Workflow:**
- **Member Submission (Input):** Register a new member on /login (alex / pass123), log in, and submit an activity on /dashboard with Description: Cleaned chapter room and Points: 10.
- **Stored Record in activities.txt (Output):**
  ```text
  a1b2c3d4|alex|Cleaned chapter room|10|PENDING
  ```
- **Admin Approval & Leaderboard (Output):** Log in as admin (admin123) and click Approve next to alex's submission. The status updates to APPROVED in activities.txt and the Leaderboard updates to show alex at Rank 1 with 10 points.

## Roadmap

- [x] Set up repository, .gitignore, and project folder structure
- [x] Build Database class for reading and writing users.txt and activities.txt
- [x] Implement user registration, login, and HttpOnly cookie sessions
- [x] Build main dashboard with activity submission, admin approval, and live leaderboard
- [ ] Add a Reject button so admins can decline invalid point submissions
- [ ] Add preset activity categories and photo proof uploads

## Demo

[Watch the Video Walkthrough](https://youtu.be/Sid0AN7uFAE)

## Author

Guilherme Lopes
