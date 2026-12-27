package main

import "os"

type Config struct {
    RedisHost        string
    RedisPort        string
    RedisTaskChannel string
    RedisResultChannel string
    FilesDir         string
    WorkerID string
}

func LoadConfig() Config {
    return Config{
        RedisHost:        getEnv("REDIS_HOST", "localhost"),
        RedisPort:        getEnv("REDIS_PORT", "6379"),
        RedisTaskChannel: getEnv("REDIS_GO_CHANNEL", "hash-go"),
        RedisResultChannel: getEnv("REDIS_GO_RESULT_CHANNEL", "go-worker-result"),
        FilesDir:         getEnv("FILES_DIR", "/app/files"),
        WorkerID: getEnv("WORKER_ID", "go-worker-01"),
    }
}

func getEnv(key, fallback string) string {
    value := os.Getenv(key)

    if value == "" {
        return fallback
    }

    return value
}
