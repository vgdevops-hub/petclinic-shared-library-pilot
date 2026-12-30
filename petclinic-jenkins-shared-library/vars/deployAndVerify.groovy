/** Deploy, verify, smoke-test, record verified image, and preserve automatic rollback. */
def call() {
    def clusterUp = sh(returnStatus: true,
        script: 'aws eks describe-cluster --name "$EKS_CLUSTER" --region "$AWS_REGION" >/dev/null 2>&1') == 0
    if (!clusterUp) {
        env.DEPLOY_SKIPPED = 'true'
        echo "EKS cluster ${env.EKS_CLUSTER} not found (or not visible to this role): image pushed, deployment skipped."
        return
    }

    def deployImage = params.DRILL_BAD_DEPLOY ? "${env.IMAGE_URI}-broken" : env.IMAGE_URI
    def rolloutTimeout = params.DRILL_BAD_DEPLOY ? '90s' : '420s'
    withEnv(["KUBECONFIG=${env.WORKSPACE}/.kubeconfig", "DEPLOY_IMAGE=${deployImage}", "ROLLOUT_TIMEOUT=${rolloutTimeout}"]) {
        sh 'aws eks update-kubeconfig --name "$EKS_CLUSTER" --region "$AWS_REGION"'
        try {
            sh '''
              kubectl -n "$K8S_NAMESPACE" annotate deployment/"$SERVICE" \\
                kubernetes.io/change-cause="build $BUILD_NUMBER commit $SHORT_SHA" --overwrite
              kubectl -n "$K8S_NAMESPACE" set image deployment/"$SERVICE" "$SERVICE=$DEPLOY_IMAGE"
              kubectl -n "$K8S_NAMESPACE" rollout status deployment/"$SERVICE" --timeout="$ROLLOUT_TIMEOUT"
            '''
            sh '''
              LIVE="$(kubectl -n "$K8S_NAMESPACE" get deployment/"$SERVICE" -o jsonpath='{.spec.template.spec.containers[0].image}')"
              [ "$LIVE" = "$IMAGE_URI" ] || { echo "Deployed image $LIVE does not match $IMAGE_URI"; exit 1; }
              READY="$(kubectl -n "$K8S_NAMESPACE" get deployment/"$SERVICE" -o jsonpath='{.status.readyReplicas}')"
              [ "${READY:-0}" -ge 1 ] || { echo "No Ready replicas"; exit 1; }
            '''

            def smokePod = "smoke-${env.SERVICE}-${env.BUILD_NUMBER}"
            def smokeUrl = "http://${env.SERVICE}:${env.SERVICE_PORT}/actuator/health"
            def smokeOverrides = '{"spec":{"securityContext":{"runAsNonRoot":true,"runAsUser":10001,"seccompProfile":{"type":"RuntimeDefault"}},"containers":[{"name":"' + smokePod + '","image":"public.ecr.aws/docker/library/busybox:1.36","command":["wget","-qO-","-T","5","' + smokeUrl + '"],"securityContext":{"allowPrivilegeEscalation":false,"capabilities":{"drop":["ALL"]}}}]}}'
            withEnv(["SMOKE_POD=${smokePod}", "SMOKE_OVERRIDES=${smokeOverrides}"]) {
                sh '''
                  kubectl -n "$K8S_NAMESPACE" run "$SMOKE_POD" --rm -i --restart=Never \\
                    --labels=app.kubernetes.io/name=smoke-test \\
                    --image=public.ecr.aws/docker/library/busybox:1.36 --overrides="$SMOKE_OVERRIDES" \\
                    2>&1 | grep -q '"status":"UP"'
                '''
            }
            sh '''
              OLD="$(kubectl -n "$K8S_NAMESPACE" get deployment/"$SERVICE" -o jsonpath='{.metadata.annotations.petclinic-verified-images}')"
              NEWLIST="$({ printf '%s' "$OLD" | xargs -n1 | grep -vxF "$IMAGE_URI" || true; echo "$IMAGE_URI"; } | grep -v '^$' | tail -5 | paste -sd' ' -)"
              kubectl -n "$K8S_NAMESPACE" annotate deployment/"$SERVICE" petclinic-verified-images="$NEWLIST" --overwrite
            '''
        } catch (err) {
            echo "Deployment verification failed: ${err}. Rolling back to the previous revision (no rebuild)."
            sh '''
              kubectl -n "$K8S_NAMESPACE" rollout undo deployment/"$SERVICE"
              kubectl -n "$K8S_NAMESPACE" rollout status deployment/"$SERVICE" --timeout=420s
            '''
            env.ROLLED_BACK = 'true'
            throw err
        }
    }
}
