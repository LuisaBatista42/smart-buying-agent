# Smart Buying Agent

An AI-powered purchasing assistant built with Java, Spring Boot, PostgreSQL, and Google Gemini.

The project explores how Large Language Models (LLMs) and function calling can support purchasing workflows by understanding user requirements, searching product catalogs, and generating contextual recommendations.

## Overview

Smart Buying Agent allows users to interact with an AI assistant using natural language.

The application can:

- Understand purchasing requirements through natural language.
- Extract structured purchasing intent, including product category, purpose, budget, and currency.
- Search available products using LLM function calling.
- Execute multiple tool calls within the same interaction.
- Handle iterative tool calling, allowing the LLM to request additional information before generating its final response.
- Manage products and purchase requests through backend services.

The agent does not execute purchases autonomously. It focuses on helping users explore products and understand their purchasing options.

## Architecture

The application follows a layered architecture, separating business logic, agent orchestration, tool execution, and external integrations.

```text
                 Client
                   |
                   v
             AgentController
                   |
                   v
              AgentService
                   |
          +--------+---------+
          |                  |
          v                  v
 AgentInteractionClient  PurchaseIntentGenerator
          |                  |
          +--------+---------+
                   |
                   v
              GeminiClient
                   |
                   v
              Gemini API


          AgentService
               |
               v
          ToolDispatcher
               |
               v
           ToolRegistry
               |
               v
            AgentTool
               |
               v
        SearchProductsTool
               |
               v
          ProductService
               |
               v
           PostgreSQL
```

### Main components

| Component | Responsibility |
|---|---|
| `AgentService` | Orchestrates agent interactions and the tool calling loop. |
| `AgentInteractionClient` | Defines the contract for starting and continuing LLM interactions. |
| `GeminiClient` | Implements communication with Google's Gemini API. |
| `PurchaseIntentGenerator` | Defines the structured purchasing intent extraction contract. |
| `ToolRegistry` | Registers available agent tools. |
| `ToolDispatcher` | Validates and dispatches function calls to the appropriate tool. |
| `AgentTool` | Defines the common contract for agent tools. |
| `SearchProductsTool` | Searches the product catalog based on the requested filters. |
| `ProductService` | Handles product catalog operations. |
| `PurchaseRequestService` | Handles purchase request creation and management. |

## Agent Workflow

### 1. Natural Language Interaction

The user sends a message describing their purchasing needs.

Example:

```text
I need a laptop for software development.
My budget is 5000 BRL.
```

The application sends the message and system instructions to Gemini.

### 2. Structured Output

The application can extract purchasing intent into a structured representation:

```json
{
  "category": "laptop",
  "purpose": "software development",
  "budget": 5000,
  "currency": "BRL"
}
```

Structured output makes the extracted information easier for backend services to consume and validate.

### 3. Function Calling

When additional information is needed, Gemini can request an available tool.

For example:

```text
search_products
```

The `ToolDispatcher` identifies the requested tool through the `ToolRegistry` and executes it.

The tool queries the product catalog and returns its results.

### 4. Tool Calling Loop

The application sends the tool execution results back to Gemini.

Gemini can then:

- Generate a final response.
- Request additional tool executions.

The `AgentService` orchestrates this process until a final response is generated or the maximum number of tool calling iterations is reached.

The current implementation limits execution to five tool calling rounds.

## Technologies

- **Java 21**
- **Spring Boot 4.2.0**
- **Spring Web MVC**
- **Spring Data JPA**
- **Spring Validation**
- **PostgreSQL**
- **Google Gemini Interactions API**
- **Jackson**
- **Maven**
- **JUnit 5**
- **Mockito**
- **MockRestServiceServer**
- **Testcontainers**
- **Spring Boot Actuator**
- **Resilience4j Spring Cloud Circuit Breaker dependency**

## Requirements

Before running the application, make sure you have:

- Java 21 or later.
- PostgreSQL.
- A Google Gemini API key.
- Maven, or the Maven Wrapper included in the project.

## Configuration

The application uses environment variables for database credentials and Gemini configuration.

| Variable | Description | Default |
|---|---|---|
| `DB_URL` | PostgreSQL JDBC connection URL | `jdbc:postgresql://localhost:5432/smart_buying` |
| `DB_USERNAME` | Database username | `smartbuying` |
| `DB_PASSWORD` | Database password | `smartbuying_dev` |
| `GEMINI_API_KEY` | Google Gemini API key | Required |
| `GEMINI_MODEL` | Gemini model identifier | `gemini-3.8-flash` |

Example environment configuration:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/smart_buying
export DB_USERNAME=smartbuying
export DB_PASSWORD=smartbuying_dev

export GEMINI_API_KEY=your_api_key
export GEMINI_MODEL=gemini-3.5-flash-lite
```

The model can be changed without modifying the application code.

## Running the Application

### 1. Create the PostgreSQL database

Create a database named `smart_buying` and configure the credentials used by the application.

### 2. Configure environment variables

Set the required environment variables, especially `GEMINI_API_KEY`.

### 3. Start the application

Using the Maven Wrapper:

```bash
./mvnw spring-boot:run
```

The application starts on the default Spring Boot port:

```text
http://localhost:8080
```

## API Endpoints

### Chat with the Agent

**POST** `/api/agent/chat`

Request:

```json
{
  "message": "I need a laptop for software development under 5000 BRL."
}
```

Response:

```json
{
  "response": "I found some laptops that match your requirements..."
}
```

### Extract Purchasing Intent

**POST** `/api/agent/intent`

Request:

```json
{
  "message": "I need a laptop for development with a budget of 5000 BRL."
}
```

Response:

```json
{
  "category": "laptop",
  "purpose": "software development",
  "budget": 5000,
  "currency": "BRL"
}
```

Both endpoints validate that the message is not blank.

## Testing

Run the complete test suite:

```bash
./mvnw clean test
```

The project includes automated tests covering:

- Product CRUD operations.
- Purchase request creation and validation.
- Structured purchasing intent extraction.
- Gemini HTTP integration.
- Tool registration and dispatching.
- Single and multiple tool calls.
- Multiple tool calling iterations.
- Maximum iteration limits.
- Empty and invalid LLM responses.
- Tool execution failures.

External LLM interactions are mocked in automated tests, avoiding unnecessary API calls and making the test suite deterministic.

## Design Decisions

### Provider Abstraction

The `AgentInteractionClient` interface separates agent orchestration from the underlying LLM provider.

This makes it possible to introduce another provider implementation without coupling the agent business logic to Gemini-specific classes.

### Tool Registry and Dispatcher

Tools follow a common `AgentTool` contract.

The registry manages available tools, while the dispatcher handles their execution. This makes the agent extensible as new capabilities are introduced.

### Bounded Tool Calling

The agent limits tool calling to five rounds per interaction to prevent unbounded execution and help control resource consumption.

### Purchase Request Price Snapshot

Purchase request items preserve the product price at the time the request is created.

This prevents subsequent catalog price changes from altering the historical value of an existing request.

## Future Improvements

Potential next steps include:

- Purchasing policies and budget validation.
- Human approval workflows.
- Retry and exponential backoff for transient LLM failures.
- Circuit breaker integration.
- Idempotency for purchase operations.
- Structured error handling for tool execution.
- Audit logging.
- Observability and distributed tracing.
- LLM evaluation and quality metrics.
- Containerization and CI/CD automation.
- Authentication and authorization.

---

**Smart Buying Agent** is a learning and portfolio project exploring the integration of LLM-based agents into backend purchasing workflows.