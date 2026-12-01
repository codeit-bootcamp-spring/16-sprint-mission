현재 ZIP은 Gradle Wrapper JAR 바이너리를 포함하지 않습니다. 기존 프로젝트 gradle/wrapper/gradle-wrapper.jar가 있으면 그대로 사용합니다. macOS의 ./gradlew는 JAR가 없을 경우 Gradle 9.2.1 배포판을 공식 배포 서버에서 다운로드해 실행합니다. 외부 네트워크 연결이 필요합니다.
