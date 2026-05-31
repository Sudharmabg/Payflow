Conceptual Write-Up

Question 1: Request Lifecycle

When a client sends a POST request to register a user, the request travels over the network and is intercepted by the Dispatcher Servlet, which acts as the front controller of our web application. The Dispatcher Servlet consults the Handler Mapping to identify the exact controller method that matches the endpoint path. Once located, the Dispatcher Servlet invokes the Handler Adapter, which is responsible for parsing parameters, executing bean validations, and ultimately executing the target method in our controller. Finally, the controller takes the parsed payload and passes it down to the business service layer for registration.


Question 2: Serialization

When you post a JSON payload to the server, Spring Boot utilizes the Jackson ObjectMapper library to deserialize the raw JSON text into a Java request object. Jackson reads the JSON keys and maps them directly to the fields in the target Java class by matching their names. If the client sends the key upi_id instead of upiId, Jackson will fail to match the key to the camelCase Java field, resulting in the field being set to null. This occurs because Jackson expects the JSON keys to match the Java property names exactly unless a property annotation is explicitly added to map the snake_case format.


Question 3: Spring Boot Features

The three primary features of Spring Boot are auto-configuration, embedded servers, and starter dependencies. In our PayFlow application, auto-configuration automatically configures our H2 datasource, entity manager, and transaction properties without any manual setup. The embedded server feature bundles an Apache Tomcat container directly within our application JAR so we can run our API instantly on port 8080. Lastly, starter dependencies like the web and validation starters manage all transitive dependencies and their compatible versions automatically behind the scenes.


Question 4: Spring vs. Spring Boot

If we had constructed PayFlow using plain Spring, we would have been forced to manually install and configure an external web server like Tomcat, register the Dispatcher Servlet in configuration classes, and write lengthy boilerplate beans to initialize our datasource, entity manager factory, and transaction manager. In contrast, Spring Boot takes care of all this configuration automatically. It detects the dependencies present on our classpath and configures our database connection, transaction manager, and server servlet boundaries with optimized defaults, saving massive boilerplate setup.


Question 5: Stateless REST

Statelessness in REST architecture means that the server does not store any client session context or history about previous interactions on its local memory heap. Every single incoming HTTP request must be completely self-contained and carry all the payload parameters and credentials necessary to satisfy it. This architectural trait is highly important if PayFlow eventually runs on three servers behind a load balancer, as any of the three servers can handle any incoming request. Because no session state is local to a specific node, the load balancer can distribute traffic randomly among the servers without losing user context or requiring complex cluster synchronization.


Question 6: Persistence

If we had saved our transaction records inside a standard Java List rather than a relational database, restarting the server or experiencing an unexpected crash would wipe the volatile JVM heap memory, causing all historical transaction logs to vanish forever. This loss of data occurs because memory structures are non-persistent and do not survive application lifecycle restarts. Such behavior is completely unacceptable for a payments app, which requires absolute durability, audit trails, and strict transaction isolation guarantees to ensure financial consistency and prevent fraud.
