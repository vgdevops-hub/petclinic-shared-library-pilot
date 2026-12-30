/** Execute the original rebuild-free manual rollback procedure. */
def call() {
    def to = params.ROLLBACK_REVISION?.trim() ? "--to-revision=${params.ROLLBACK_REVISION.trim()}" : ''
    withEnv(["KUBECONFIG=${env.WORKSPACE}/.kubeconfig", "TO=${to}"]) {
        sh 'aws eks update-kubeconfig --name "$EKS_CLUSTER" --region "$AWS_REGION"'
        sh '''
          NS="$K8S_NAMESPACE"
          kubectl -n "$NS" rollout history deployment/"$SERVICE"
          CURRENT="$(kubectl -n "$NS" get deployment/"$SERVICE" -o jsonpath='{.spec.template.spec.containers[0].image}')"
          LIST="$(kubectl -n "$NS" get deployment/"$SERVICE" -o jsonpath='{.metadata.annotations.petclinic-verified-images}')"
          echo "Running now     : $CURRENT"
          echo "Verified images : $LIST"

          if [ -n "$TO" ]; then
            kubectl -n "$NS" rollout undo deployment/"$SERVICE" $TO
          else
            TARGET="$(printf '%s' "$LIST" | xargs -n1 | grep -v '^$' | grep -vxF "$CURRENT" | tail -1 || true)"
            if [ -z "$TARGET" ]; then
              echo "No earlier verified image is recorded: falling back to the previous Kubernetes revision."
              kubectl -n "$NS" rollout undo deployment/"$SERVICE"
            else
              echo "Rolling back to verified image: $TARGET"
              kubectl -n "$NS" annotate deployment/"$SERVICE" kubernetes.io/change-cause="manual rollback to $TARGET (build $BUILD_NUMBER)" --overwrite
              kubectl -n "$NS" set image deployment/"$SERVICE" "$SERVICE=$TARGET"
              REMAIN="$(printf '%s' "$LIST" | xargs -n1 | grep -v '^$' | grep -vxF "$CURRENT" | paste -sd' ' - || true)"
              kubectl -n "$NS" annotate deployment/"$SERVICE" petclinic-verified-images="$REMAIN" --overwrite
            fi
          fi

          kubectl -n "$NS" rollout status deployment/"$SERVICE" --timeout=420s
          echo "Now running: $(kubectl -n "$NS" get deployment/"$SERVICE" -o jsonpath='{.spec.template.spec.containers[0].image}')"
        '''
    }
}
