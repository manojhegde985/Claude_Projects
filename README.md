# claude-ask

Needs Java 17+ and Gradle (or open in IntelliJ, which sets it up for you).

One-time, generate the Gradle wrapper:

    gradle wrapper

Run:

    export ANTHROPIC_API_KEY=your_key_here
    ./gradlew bootRun

Test:

    curl -X POST localhost:8080/ask \
      -H "Content-Type: application/json" \
      -d '{"question":"What is a Spring Boot starter?"}'

RAG test (reads the .md, .txt and .pdf files in the notes/ folder):

    curl -X POST localhost:8080/rag/ask \
      -H "Content-Type: application/json" \
      -d '{"question":"Which AWS storage can be shared by many EC2 instances?"}'
