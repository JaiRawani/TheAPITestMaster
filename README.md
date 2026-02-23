# 🤖 APITestMaster — AI-Powered API Test Generator

APITestMaster is an intelligent automation framework that converts **cURL commands → fully executable API tests** using **OpenAI + Java + TestNG + RestAssured**.

This project demonstrates how AI can accelerate API automation by automatically generating test cases, validations, and execution-ready test classes.

---

# ✨ Key Features

## 🧠 AI Test Generation

* Converts raw **cURL requests** into:

  * RestAssured test scripts
  * Assertions & validations
  * TestNG test classes
* Reduces manual API test creation effort by **80–90%**

## ⚡ One-Click Execution

* Generates test files automatically
* Runs tests using **TestNG**
* Produces execution reports

## 🔁 Smart Retry Mechanism

* Automatically retries failed tests
* Helps reduce flaky test failures

## 📊 Reporting Support

* Integrated with **Extent Reports**
* Clear test execution logs and results

---

# 🏗️ Tech Stack

| Category       | Tools          |
| -------------- | -------------- |
| Language       | Java 17+       |
| Build Tool     | Maven          |
| Test Framework | TestNG         |
| API Testing    | RestAssured    |
| AI Integration | OpenAI API     |
| Reporting      | Extent Reports |

---

# 📂 Project Structure

```
src/main/java/
│
├── ai/
│   ├── AITestGenerator.java
│   ├── OpenAIClient.java
│   └── PromptBuilder.java
│
├── parser/
│   ├── CurlParser.java
│   └── JsonExtractor.java
│
├── testengine/
│   ├── TestMasterAction.java
│   ├── RetryUtils.java
│   └── ExtentTestNGListener.java
│
└── Main.java
```

---

# 🚀 How It Works

### Step 1 — Provide cURL Request

Example:

```
curl -X GET https://reqres.in/api/users/2
```

### Step 2 — AI Generates Test

The framework:

1. Parses the cURL
2. Sends structured prompt to OpenAI
3. Generates TestNG + RestAssured test class
4. Saves the file automatically

### Step 3 — Run Tests

```
mvn clean test
```

---

# 🔑 Setup

## 1️⃣ Clone Repo

```
git clone https://github.com/your-username/APITestMaster.git
cd APITestMaster
```

## 2️⃣ Add OpenAI API Key (Required)

### Mac/Linux

```
export OPENAI_API_KEY=your_api_key_here
```

### Windows

```
setx OPENAI_API_KEY "your_api_key_here"
```

⚠️ Never commit your API key to GitHub.

---

## 3️⃣ Run Project

```
mvn clean install
mvn test
```

---

# 🎯 Example Generated Test

```java
@Test
publ
```
