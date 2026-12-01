@echo off
if exist "%~dp0gradle\wrapper\gradle-wrapper.jar" (
 java -cp "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
) else (
 echo Gradle Wrapper jar is missing. Install Gradle or copy gradle/wrapper/gradle-wrapper.jar from the existing project.
 exit /b 1
)
