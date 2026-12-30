/** Build the selected Maven module and its reactor dependencies. */
def call() {
    sh './mvnw -B -ntp -pl "$MODULE" -am clean package'
}
