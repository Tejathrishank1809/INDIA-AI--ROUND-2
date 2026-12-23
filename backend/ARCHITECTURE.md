# Twiggy Genie — System Architecture

## 1. Overview

Twiggy Genie is an AI-powered food ordering application built using React, Spring Boot, Google Gemini, MCP tool integration and PostgreSQL.

The architecture separates the frontend, AI agent, backend business logic and database responsibilities.

## 2. High-Level Architecture

```text
                  CUSTOMER
                     |
                     v
               REACT FRONTEND
                     |
                 HTTP + JWT
                     |
                     v
             SPRING BOOT BACKEND
                     |
              AGENT CONTROLLER
                     |
                     v
            GEMINI AGENT SERVICE
                     |
                     v
                GOOGLE GEMINI
                     |
               FUNCTION CALLING
                     |
                     v
                  MCP TOOLS
                     |
                     v
              MCP TOOL SERVICE
                     |
                     v
              BUSINESS SERVICES
                 /        \
               CART      ORDERS
                 \        /
                  JPA LAYER
                     |
                     v
                 POSTGRESQL
```

## 3. Architecture Components

### 3.1 React Frontend

The React frontend provides the customer interface.

Responsibilities:

- Customer login and authentication.
- AI chatbot interaction.
- Restaurant discovery.
- Menu browsing.
- Shopping cart management.
- Order preview and confirmation.
- Order tracking and cancellation.

### 3.2 Spring Boot Backend

The backend provides REST APIs and handles application business logic.

Responsibilities:

- Authentication and authorization.
- Restaurant and menu operations.
- Cart management.
- Order processing.
- MCP request handling.
- AI agent communication.

### 3.3 Gemini Agent Service

The Gemini Agent Service connects the application to Google's Gemini model using the Google GenAI Java SDK.

Responsibilities:

- Send customer messages to Gemini.
- Supply system instructions.
- Provide available function definitions.
- Process Gemini function calls.
- Execute approved backend tools.
- Return tool results to Gemini.
- Generate natural-language responses.

### 3.4 MCP Tool Service

The MCP Tool Service exposes reusable business operations to the AI agent.

Supported conversational tools:

- search_restaurants
- get_menu
- add_to_cart
- view_cart
- preview_order
- track_order

The MCP controller also exposes order placement and cancellation operations.

### 3.5 PostgreSQL Database

PostgreSQL provides persistent storage for:

- Customer accounts.
- Restaurant information.
- Dish information.
- Shopping carts.
- Cart items.
- Customer orders.
- Order items.

## 4. AI Agent Execution Flow

1. Customer enters a natural-language request in the React frontend.
2. The frontend sends the message to the Spring Boot agent endpoint.
3. AgentController receives the request.
4. GeminiAgentService sends the conversation and available tool definitions to Gemini.
5. Gemini determines whether a backend tool is required.
6. The backend executes the selected tool through McpToolService.
7. The tool result is returned to Gemini.
8. Gemini generates a natural-language response.
9. The frontend displays the response to the customer.

## 5. Authentication and Authorization

The application uses JWT-based authentication.

1. Customer registers or logs in.
2. Backend validates credentials.
3. Passwords are protected using BCrypt.
4. Successful authentication returns a JWT.
5. Protected endpoints validate the JWT.
6. The authenticated customer identity determines cart and order ownership.

## 6. Order Processing Workflow

```text
       CUSTOMER
           |
           v
      ADD TO CART
           |
           v
      ORDER PREVIEW
           |
           v
  AWAITING_CONFIRMATION
           |
           | Explicit customer confirmation
           v
         PLACED
           |
           | Eligible cancellation
           v
       CANCELLED
```

Order preview and order placement are separate operations.

The conversational AI does not directly place or cancel orders. The customer must use the application's explicit controls.

## 7. MCP Integration

The backend exposes an HTTP endpoint:

`POST /mcp`

The endpoint supports JSON-RPC methods for initialization, ping, tool discovery and tool execution.

MCP tools reuse backend business services for restaurant, menu, cart and order operations.

The endpoint uses JWT authentication to scope customer operations.

## 8. Security Boundaries

- JWT protects customer-specific operations.
- Customer identity is derived from authentication.
- Cart and order access is user-scoped.
- Order placement requires explicit confirmation.
- Database credentials and API keys remain private.
- Restaurant and dish dataset content is treated as untrusted input.

## 9. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React, Vite |
| Backend | Java, Spring Boot |
| AI | Google Gemini |
| AI SDK | Google GenAI Java SDK |
| Tool Integration | MCP |
| Database | PostgreSQL |
| Authentication | Spring Security, JWT |
| Password Hashing | BCrypt |
| Backend Build | Maven |

## 10. Verification

Manual verification included:

- Authentication.
- Gemini conversational responses.
- Restaurant and menu search.
- Cart operations.
- Order preview.
- Explicit order placement.
- Order cancellation.
- Duplicate cancellation protection.

Backend Maven build completed successfully.

Frontend production build completed successfully.

