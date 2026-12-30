/** Preserve the existing Trivy filesystem/dependency policy. */
def call() {
    sh '''
      trivy fs --no-progress --scanners vuln --severity CRITICAL \\
        --ignore-unfixed --exit-code 1 "$MODULE"
    '''
}
