all:
	mvn package -DskipTests
test:
	mvn package
clean:
	mvn clean
doxygen:
	mkdir -p compiler/target/doxygen
	cd compiler && doxygen src/main/doxygen/doxygen.conf

