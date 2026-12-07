@groovy.transform.Field String MAVEN_VERSION = '3.9.6'
@groovy.transform.Field Map<String, String> JAVA_VERSIONS = [
	'8' : '8.0.462-zulu',
	'11': '11.0.29-zulu',
	'17': '17.0.17-zulu',
	'21': '21.0.9-zulu',
	'25': '25.0.1-zulu',
]
// -P profile enabling deploy, sources, javadoc and GPG signing (maven.deploy.skip=true without it)
@groovy.transform.Field String PUBLISH_PROFILE = 'sign-and-publish'
@groovy.transform.Field String VERSION_VARIANT = '${version-variant}'

// Runs maven with the given JDK (sdkman)
void runMaven(String jdk, String args) {
	sh """#!/bin/bash
		export SDKMAN_DIR="\$HOME/.sdkman"
		[[ -s "\$SDKMAN_DIR/bin/sdkman-init.sh" ]] && source "\$SDKMAN_DIR/bin/sdkman-init.sh"
		sdk install java ${JAVA_VERSIONS[jdk]} && sdk use java ${JAVA_VERSIONS[jdk]}
		sdk install maven ${MAVEN_VERSION} && sdk use maven ${MAVEN_VERSION}

		# After sdkman init - it is not set -e safe
		set -e
		mvn -B ${args}
	"""
}

// null for the scheduled (pollSCM/cron) run
String startedBy() {
	if (currentBuild.getBuildCauses('hudson.triggers.TimerTrigger$TimerTriggerCause') || currentBuild.getBuildCauses('hudson.triggers.SCMTrigger$SCMTriggerCause')) {
		return null
	}
	def userCause = currentBuild.getBuildCauses('hudson.model.Cause$UserIdCause')
	if (userCause) {
		return userCause[0].userName ?: userCause[0].userId
	}
	// No spread operator - not supported by CPS
	def causes = []
	for (def cause : currentBuild.getBuildCauses()) {
		causes.add(cause.shortDescription)
	}
	return causes ? causes.join(', ') : 'unknown'
}

// "<jam.version>0.9.22${version-variant}-SNAPSHOT</jam.version>" -> "0.9.22-SNAPSHOT"
@NonCPS
String jamVersionOf(String pom) {
	def start = pom.indexOf('<jam.version>')
	def end = pom.indexOf('</jam.version>')
	if (start < 0 || end < start) {
		return null
	}
	def raw = pom.substring(start + '<jam.version>'.length(), end).trim()
	// Without the variant the jdk8 and jdk11 artifacts would get the same version
	return raw.contains(VERSION_VARIANT) ? raw.replace(VERSION_VARIANT, '') : null
}

// "0.9.23-SNAPSHOT" -> "<jam.version>0.9.23${version-variant}-SNAPSHOT</jam.version>"
@NonCPS
String withJamVersion(String pom, String version) {
	def start = pom.indexOf('<jam.version>') + '<jam.version>'.length()
	def end = pom.indexOf('</jam.version>')
	def snapshot = version.endsWith('-SNAPSHOT')
	def base = snapshot ? version.substring(0, version.length() - '-SNAPSHOT'.length()) : version
	return pom.substring(0, start) + base + VERSION_VARIANT + (snapshot ? '-SNAPSHOT' : '') + pom.substring(end)
}

// "0.9.22" -> "0.9.23"; null when the last part is not a number
@NonCPS
String nextVersionOf(String version) {
	def idx = version.lastIndexOf('.')
	def last = version.substring(idx + 1)
	return last ==~ /\d+/ ? version.substring(0, idx + 1) + (Long.parseLong(last) + 1) : null
}

String readJamVersion() {
	def version = jamVersionOf(readFile(file: 'pom.xml', encoding: 'UTF-8'))
	if (!version) {
		error("pom.xml: <jam.version> with ${VERSION_VARIANT} not found")
	}
	return version
}

void writeJamVersion(String version) {
	writeFile(file: 'pom.xml', encoding: 'UTF-8', text: withJamVersion(readFile(file: 'pom.xml', encoding: 'UTF-8'), version))
	if (readJamVersion() != version) {
		error("pom.xml: <jam.version> was not changed to ${version}")
	}
}

// Line 1 version/release (user), line 2 test results so far - refreshed after every test stage
void updateDescription(String noTests) {
	currentBuild.description = "${env.DESCRIPTION_HEADER ?: ''}\nTests: ${env.TEST_SUMMARY ?: noTests}"
}

// junit per JDK stage ('clean' leaves only that JDK's reports); "jdk-8: 254 passed, 1 failed" appended to TEST_SUMMARY
void recordTests(String jdk) {
	def result = junit(testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true)
	def total = result?.totalCount ?: 0
	def stats = total == 0 ? 'no results'
		: "${result.passCount} passed${result.failCount ? ", ${result.failCount} failed" : ''}${result.skipCount ? ", ${result.skipCount} skipped" : ''}"
	env.TEST_SUMMARY = (env.TEST_SUMMARY ? "${env.TEST_SUMMARY} | " : '') + "jdk-${jdk}: ${stats}"
	updateDescription('running')
}

// Single release badge shown from the start, replaced on every release step; colour = state (default blue = released)
void releaseBadge(String icon, String text, String style, String link) {
	if (env.RELEASE_BADGE_ID) {
		removeBadges(id: env.RELEASE_BADGE_ID)
	}
	def badge = [icon: "${icon} plugin-ionicons-api", text: text]
	if (style) {
		badge.style = style
	}
	if (link) {
		badge.link = link
	}
	env.RELEASE_BADGE_ID = addBadge(badge).getId()
}

// All variants already in Nexus (not only the last one) - shown when a later step fails
void deployed(String variant) {
	env.DEPLOYED = env.DEPLOYED ? "${env.DEPLOYED}, ${variant}" : variant
}

void releaseStep(String step) {
	if (params.RELEASE) {
		env.RELEASE_STEP = step
		releaseBadge('symbol-bag-check', "Release${env.JAM_RELEASE_VERSION ? " ${env.JAM_RELEASE_VERSION}" : ''}: ${step}", 'color: var(--warning-color)', null)
	}
}

pipeline {
	agent any
	parameters {
		booleanParam(name: 'RELEASE', defaultValue: false, description: 'Release: set the release version in pom.xml (current version without -SNAPSHOT), deploy jdk-8 and jdk-11 with -Psign-and-publish, then set the next -SNAPSHOT version (last number + 1) and push both commits with the release-<version> tag. Nothing is pushed when a deploy fails.')
		booleanParam(name: 'SIGN_AND_PUBLISH', defaultValue: false, description: 'SNAPSHOT build: activate -Psign-and-publish in the deploy stages (sources, javadoc, GPG signing, deploy to Nexus). Always on for RELEASE.')
	}
	options {
		// Workspace is wiped first, so checkout is done explicitly
		skipDefaultCheckout()
		disableConcurrentBuilds()
		ansiColor('xterm')
		buildDiscarder(logRotator(numToKeepStr: '50', artifactNumToKeepStr: '5'))
		// A release must not be killed between the jdk-8 and jdk-11 deploy
		timeout(time: 15, unit: 'MINUTES')
		timestamps()
	}
	environment {
		// Same as scm developerConnection in pom.xml
		GIT_PUSH_URL = 'git@github.com:AnnotationSro/java-annotation-mapper.git'
		RELEASE_BROWSE_URL = 'https://nexus.annotation.sk/#browse/browse:annotation-releases:sk%2Fannotation%2Flibrary%2Fjam%2Fjam-processor%2F'
	}

	stages {
		stage('Checkout') {
			steps {
				// Version is not known yet - who and what is shown before anything else
				script {
					def requestedBy = startedBy()
					env.DESCRIPTION_HEADER = "${params.RELEASE ? 'Release' : 'Build'}${requestedBy ? " (${requestedBy})" : ''}"
					updateDescription('waiting')
				}
				releaseStep('requested - checkout')
				cleanWs()
				script {
					def scmVars = checkout scm
					env.GIT_BRANCH_NAME = env.BRANCH_NAME ?: (scmVars.GIT_BRANCH ?: 'master').replaceFirst('^origin/', '')
					env.DEPLOY_PROFILES = params.RELEASE || params.SIGN_AND_PUBLISH ? ",${PUBLISH_PROFILE}" : ''
					def pomVersion = readJamVersion()
					def user = startedBy()
					if (params.RELEASE) {
						if (!pomVersion.endsWith('-SNAPSHOT')) {
							error("RELEASE needs a -SNAPSHOT version in pom.xml, found ${pomVersion}")
						}
						env.JAM_RELEASE_VERSION = pomVersion.replace('-SNAPSHOT', '')
						env.JAM_NEXT_VERSION = nextVersionOf(env.JAM_RELEASE_VERSION) ?: ''
						if (!env.JAM_NEXT_VERSION) {
							error("Cannot compute the next version from ${env.JAM_RELEASE_VERSION} - the last part must be a number")
						}
						env.RELEASE_TAG = "release-${env.JAM_RELEASE_VERSION}"
						env.DESCRIPTION_HEADER = "Release ${env.JAM_RELEASE_VERSION} -> ${env.JAM_NEXT_VERSION}-SNAPSHOT${user ? " (${user})" : ''}"
					} else {
						env.DESCRIPTION_HEADER = "${pomVersion}${env.DEPLOY_PROFILES ? " -P${PUBLISH_PROFILE}" : ''}${user ? " (${user})" : ''}"
					}
					updateDescription('running')
					releaseStep('requested - running tests')
				}
			}
		}
		stage('Tests jdk-8') {
			steps {
				runMaven('8', 'clean test -Pjdk8,-jdk11,run-jam-tests')
			}
			post {
				always {
					recordTests('8')
				}
			}
		}
		stage('Tests jdk-11') {
			steps {
				runMaven('11', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					recordTests('11')
				}
			}
		}
		stage('Tests jdk-17') {
			steps {
				runMaven('17', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					recordTests('17')
				}
			}
		}
		stage('Tests jdk-21') {
			steps {
				runMaven('21', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					recordTests('21')
				}
			}
		}
		stage('Tests jdk-25') {
			steps {
				runMaven('25', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					recordTests('25')
				}
			}
		}
		// Local commit + tag only; pushed after both deploys succeed
		stage('Prepare release') {
			when { expression { params.RELEASE } }
			steps {
				releaseStep('preparing (version, tag)')
				// Fails before any deploy when the push would fail later (no access, branch moved, tag exists)
				sh '''#!/bin/bash
					set -e
					git checkout -B "$GIT_BRANCH_NAME"
					remote=$(git ls-remote "$GIT_PUSH_URL" "refs/heads/$GIT_BRANCH_NAME" | cut -f1)
					if [ "$remote" != "$(git rev-parse HEAD)" ]; then
						echo "Branch $GIT_BRANCH_NAME was changed in $GIT_PUSH_URL (remote: ${remote:-missing}, build: $(git rev-parse HEAD)) - run the release again"
						exit 1
					fi
					if git ls-remote --exit-code --tags "$GIT_PUSH_URL" "refs/tags/$RELEASE_TAG" >/dev/null; then
						echo "Tag $RELEASE_TAG already exists in $GIT_PUSH_URL"
						exit 1
					fi
					git config user.name >/dev/null || git config user.name 'Jenkins'
					git config user.email >/dev/null || git config user.email 'jenkins@localhost'
				'''
				writeJamVersion(env.JAM_RELEASE_VERSION)
				sh '''
					git commit -m "release $JAM_RELEASE_VERSION" pom.xml
					git tag "$RELEASE_TAG"
				'''
			}
		}
		stage('Deploy jdk-8') {
			steps {
				releaseStep('deploying jdk-8')
				runMaven('8', "clean deploy -Pjdk8,-jdk11${env.DEPLOY_PROFILES} -e")
				script {
					deployed('jdk-8')
				}
			}
		}
		stage('Deploy jdk-11') {
			steps {
				releaseStep('deploying jdk-11')
				runMaven('11', "clean deploy -P-jdk8,jdk11${env.DEPLOY_PROFILES} -e")
				script {
					deployed('jdk-11')
				}
			}
		}
		stage('Finish release') {
			when { expression { params.RELEASE } }
			steps {
				releaseStep("pushing ${env.RELEASE_TAG} and ${env.JAM_NEXT_VERSION}-SNAPSHOT")
				writeJamVersion("${env.JAM_NEXT_VERSION}-SNAPSHOT")
				// Atomic - either both commits with the tag, or nothing
				sh '''
					git commit -m "next dev $JAM_NEXT_VERSION-SNAPSHOT" pom.xml
					git push --atomic "$GIT_PUSH_URL" "HEAD:refs/heads/$GIT_BRANCH_NAME" "refs/tags/$RELEASE_TAG"
				'''
				releaseBadge('symbol-bag-check', "Released ${env.JAM_RELEASE_VERSION}", null, "${env.RELEASE_BROWSE_URL}${env.JAM_RELEASE_VERSION}")
			}
		}
	}

	post {
		always {
			script {
				updateDescription('not run')
			}
		}
		// Failed/aborted release: red badge with the failed step; a partial deploy must be visible
		unsuccessful {
			script {
				if (params.RELEASE && env.RELEASE_BADGE_ID) {
					def deployState = env.DEPLOYED ? " - ${env.DEPLOYED} ALREADY DEPLOYED, nothing pushed" : ' - nothing deployed or pushed'
					releaseBadge('symbol-bag-remove', "Release${env.JAM_RELEASE_VERSION ? " ${env.JAM_RELEASE_VERSION}" : ''} failed: ${env.RELEASE_STEP}${deployState}", 'color: var(--error-color)', null)
				}
			}
		}
		cleanup {
			deleteDir()
		}
	}
}
