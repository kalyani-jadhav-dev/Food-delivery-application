# Food Delivery Microservices (Saga pattern)

Java 17, Maven, MySQL 8.

| Service | Port | Database |
|---|---|---|
| gateway (API) | 8090 | - |
| restaurant | 8081 | food_restaurant |
| order (saga orchestrator) | 8082 | food_order |
| delivery | 8083 | food_delivery |

## Run
1. Start MySQL. Default login is root/root; otherwise set DB_USER and DB_PASSWORD in every terminal
   (PowerShell: `$env:DB_PASSWORD="yourpass"`). Databases and tables are created automatically.
2. In the project folder: `mvn clean package`
3. Open 4 terminals:

       java -jar restaurant/target/restaurant-1.0.jar
       java -jar order/target/order-1.0.jar
       java -jar delivery/target/delivery-1.0.jar
       java -jar gateway/target/gateway-1.0.jar

4. In a 5th terminal (Node.js 18+):

       cd frontend
       npm install
       npm run dev

5. Open http://localhost:5173

## Saga demo
Tick "Simulate delivery failure" and place an order: the order is cancelled and stock is restored.
There are 3 riders; click "Delivered" to free one.

## Razorpay (test mode)
Start the order service with --razorpay.key-id=... --razorpay.key-secret=...
