/** Preserve the reporting scan and the critical-vulnerability enforcement scan. */
def call() {
    sh '''
      # Visibility: HIGH+CRITICAL report, never fails the build.
      trivy image --no-progress --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed \\
        --format table --output "trivy-${SERVICE}.txt" --exit-code 0 "$IMAGE_URI"
      # Policy gate: any fixable CRITICAL fails the pipeline.
      trivy image --no-progress --scanners vuln --severity CRITICAL --ignore-unfixed \\
        --exit-code 1 "$IMAGE_URI"
    '''
}
