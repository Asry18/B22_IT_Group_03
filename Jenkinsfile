def runnerFlag(String moduleTag) {
    def runners = [
        'all': '-Dtest=AllModulesRunnerTest',
        '@m1': '-Dtest=M1RunnerTest',
        '@m2': '-Dtest=M2RunnerTest',
        '@m3': '-Dtest=M3RunnerTest',
        '@m4': '-Dtest=M4RunnerTest',
        '@m5': '-Dtest=M5RunnerTest',
        '@m6': '-Dtest=M6RunnerTest'
    ]
    return runners.get(moduleTag, '-Dtest=AllModulesRunnerTest')
}

pipeline {
    agent any

    tools {
        jdk 'JDK21'
        maven 'Maven3'
    }

    parameters {
        choice(
            name: 'MODULE_TAG',
            choices: ['@m2', 'all', '@m1', '@m3', '@m4', '@m5', '@m6'],
            description: 'Module tag to execute (@m2 default, or all for full Group 03 suite)'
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
                script {
                    def targetUrl = params.BASE_URL ?: 'http://localhost:8080'
                    sh 'java -version && mvn -version'
                    sh 'mvn -B clean test-compile'
                    sh """
                        curl -sf "${targetUrl}/api/health" > /dev/null || {
                            echo "ERROR: QA Training App is not reachable at ${targetUrl}/api/health"
                            exit 1
                        }
                        echo "QA Training App is UP at ${targetUrl}"
                    """
                }
            }
        }

        stage('3. API Regression') {
            steps {
                script {
                    def targetUrl = params.BASE_URL ?: 'http://localhost:8080'
                    def moduleTag = params.MODULE_TAG ?: '@m2'
                    def runner = runnerFlag(moduleTag)
                    def tagFilter = moduleTag == 'all'
                        ? '@api and not @known-bug'
                        : "${moduleTag} and @api and not @known-bug"

                    withCredentials([
                        usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                        usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                    ]) {
                        sh """
                            mvn -B test ${runner} \
                                -Dcucumber.filter.tags="${tagFilter}" \
                                -Dcucumber.plugin="pretty,html:target/cucumber-reports/api.html,json:target/cucumber-reports/api.json" \
                                -Dbase.url="${targetUrl}" \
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
                    def targetUrl = params.BASE_URL ?: 'http://localhost:8080'
                    def moduleTag = params.MODULE_TAG ?: '@m2'
                    def isHeadless = params.HEADLESS != null ? params.HEADLESS : true
                    def runner = runnerFlag(moduleTag)
                    def tagFilter = moduleTag == 'all'
                        ? '@ui and not @known-bug'
                        : "${moduleTag} and @ui and not @known-bug"

                    withCredentials([
                        usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                        usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                    ]) {
                        sh """
                            mvn -B test ${runner} \
                                -Dcucumber.filter.tags="${tagFilter}" \
                                -Dcucumber.plugin="pretty,html:target/cucumber-reports/ui.html,json:target/cucumber-reports/ui.json" \
                                -Dbase.url="${targetUrl}" \
                                -Dheadless="${isHeadless}" \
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
                expression { params.RUN_KNOWN_BUGS != false }
            }
            steps {
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    script {
                        def targetUrl = params.BASE_URL ?: 'http://localhost:8080'
                        def moduleTag = params.MODULE_TAG ?: '@m2'
                        def isHeadless = params.HEADLESS != null ? params.HEADLESS : true
                        def runner = runnerFlag(moduleTag)
                        def tagFilter = moduleTag == 'all'
                            ? '@known-bug'
                            : "${moduleTag} and @known-bug"

                        withCredentials([
                            usernamePassword(credentialsId: 'qa-app-admin-creds', usernameVariable: 'ADMIN_U', passwordVariable: 'ADMIN_P'),
                            usernamePassword(credentialsId: 'qa-app-client-creds', usernameVariable: 'CLIENT_U', passwordVariable: 'CLIENT_P')
                        ]) {
                            sh """
                                mvn -B test ${runner} \
                                    -Dcucumber.filter.tags="${tagFilter}" \
                                    -Dcucumber.plugin="pretty,html:target/cucumber-reports/known-bugs.html,json:target/cucumber-reports/known-bugs.json" \
                                    -Dbase.url="${targetUrl}" \
                                    -Dheadless="${isHeadless}" \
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
