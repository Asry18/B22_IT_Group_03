pipeline {
    agent any

    tools {
        jdk 'JDK21'
        maven 'Maven3'
    }

    parameters {
        choice(
            name: 'MODULE_TAG',
            choices: ['all', '@m1', '@m2', '@m3', '@m4', '@m5', '@m6'],
            description: 'Module tag to execute (all = full Group 03 suite across M1-M6)'
        )
        string(
            name: 'BASE_URL',
            defaultValue: 'http://localhost:8080',
            description: 'Running QA Training App base URL'
        )
        booleanParam(
            name: 'HEADLESS',
            defaultValue: true,
            description: 'Run Google Chrome in headless mode for UI tests'
        )
        booleanParam(
            name: 'RUN_KNOWN_BUGS',
            defaultValue: true,
            description: 'Execute non-blocking Known-Bug audit stage'
        )
    }

    environment {
        PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD = '1'
    }

    stages {
        stage('1. Checkout') {
            steps {
                checkout scm
            }
        }

        stage('2. Build & Health Check') {
            steps {
                sh 'java -version && mvn -version'
                sh 'mvn -B clean test-compile'
                sh '''
                    curl -sf "${BASE_URL}/api/health" > /dev/null || {
                        echo "ERROR: QA Training App is not reachable at ${BASE_URL}/api/health"
                        exit 1
                    }
                    echo "QA Training App is UP at ${BASE_URL}"
                '''
            }
        }

        stage('3. API Regression') {
            steps {
                script {
                    def tagFilter = params.MODULE_TAG == 'all'
                        ? '@api and not @known-bug'
                        : "${params.MODULE_TAG} and @api and not @known-bug"

                    withCredentials([
                        usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                        usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                    ]) {
                        sh """
                            mvn -B test \
                                -Dcucumber.filter.tags="${tagFilter}" \
                                -Dcucumber.plugin="pretty,html:target/cucumber-reports/api.html,json:target/cucumber-reports/api.json" \
                                -Dbase.url="${params.BASE_URL}" \
                                -Dadmin.user="\${ADMIN_U}" -Dadmin.pass="\${ADMIN_P}" \
                                -Dclient.user="\${CLIENT_U}" -Dclient.pass="\${CLIENT_P}"
                        """
                    }
                }
            }
        }

        stage('4. UI Regression (Chrome)') {
            steps {
                script {
                    def tagFilter = params.MODULE_TAG == 'all'
                        ? '@ui and not @known-bug'
                        : "${params.MODULE_TAG} and @ui and not @known-bug"

                    withCredentials([
                        usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                        usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                    ]) {
                        sh """
                            mvn -B test \
                                -Dcucumber.filter.tags="${tagFilter}" \
                                -Dcucumber.plugin="pretty,html:target/cucumber-reports/ui.html,json:target/cucumber-reports/ui.json" \
                                -Dbase.url="${params.BASE_URL}" \
                                -Dheadless="${params.HEADLESS}" \
                                -Dbrowser.channel="chrome" \
                                -Dadmin.user="\${ADMIN_U}" -Dadmin.pass="\${ADMIN_P}" \
                                -Dclient.user="\${CLIENT_U}" -Dclient.pass="\${CLIENT_P}"
                        """
                    }
                }
            }
        }

        stage('5. Known-Bug Audit (Non-Blocking)') {
            when {
                expression { params.RUN_KNOWN_BUGS }
            }
            steps {
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    script {
                        def tagFilter = params.MODULE_TAG == 'all'
                            ? '@known-bug'
                            : "${params.MODULE_TAG} and @known-bug"

                        withCredentials([
                            usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                            usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                        ]) {
                            sh """
                                mvn -B test \
                                    -Dcucumber.filter.tags="${tagFilter}" \
                                    -Dcucumber.plugin="pretty,html:target/cucumber-reports/known-bugs.html,json:target/cucumber-reports/known-bugs.json" \
                                    -Dbase.url="${params.BASE_URL}" \
                                    -Dheadless="${params.HEADLESS}" \
                                    -Dbrowser.channel="chrome" \
                                    -Dadmin.user="\${ADMIN_U}" -Dadmin.pass="\${ADMIN_P}" \
                                    -Dclient.user="\${CLIENT_U}" -Dclient.pass="\${CLIENT_P}"
                            """
                        }
                    }
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
            cucumber(
                fileIncludePattern: '**/*.json',
                jsonReportDirectory: 'target/cucumber-reports',
                sortingMethod: 'ALPHABETICAL'
            )
            archiveArtifacts artifacts: 'target/cucumber-reports/**/*', allowEmptyArchive: true
        }
    }
}
