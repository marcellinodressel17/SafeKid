# Dockerfile untuk build SafeKid (Android) via command line
# Base image sudah menyediakan Android SDK + command line tools
FROM eclipse-temurin:17-jdk-jammy

ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV ANDROID_HOME=$ANDROID_SDK_ROOT
ENV PATH=$PATH:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools

# Install dependencies dasar
RUN apt-get update && apt-get install -y --no-install-recommends \
    wget \
    unzip \
    curl \
    git \
    && rm -rf /var/lib/apt/lists/*

# Download & pasang Android command line tools
RUN mkdir -p ${ANDROID_SDK_ROOT}/cmdline-tools && \
    cd ${ANDROID_SDK_ROOT}/cmdline-tools && \
    wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O tools.zip && \
    unzip -q tools.zip && \
    rm tools.zip && \
    mv cmdline-tools latest

# Terima lisensi & install SDK components yang dibutuhkan project
RUN yes | sdkmanager --licenses > /dev/null || true
RUN sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

WORKDIR /app

# Copy seluruh source project
COPY . .

# Pastikan gradlew bisa dieksekusi
RUN chmod +x ./gradlew

# Build APK debug secara default
CMD ["./gradlew", "assembleDebug", "--stacktrace"]
