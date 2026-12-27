package main

import (
	"context"
	"encoding/json"
	"fmt"
	"log"

	"go-worker/models"
	"go-worker/redis"
	"go-worker/worker"
)

func main() {
	cfg := LoadConfig()
	ctx := context.Background()

	//Inicjalizacja klienta redis
	manager := redis.NewManager(cfg.RedisHost + ":" + cfg.RedisPort)
	defer manager.Close() // wykona się przy wyjściu z main

	// Subskrypcja kanalu RedsiTaskChannel
	sub, err := manager.Subscribe(ctx, cfg.RedisTaskChannel)
	if(err != nil) {
		log.Fatal("Redis error: ", err)
	}
	defer sub.Close()

	fmt.Println("Listening on channel: ", cfg.RedisTaskChannel)

	for msg := range sub.Channel() {
		var req models.TaskRequest

		// JSON -> struktura; &req, żeby funkcja mogła ją wypełnić
		if err := json.Unmarshal([]byte(msg.Payload), &req); err != nil {
			log.Println("zły JSON:", err)
			continue
		}
		res := worker.Process(req, cfg.FilesDir, cfg.WorkerID)

		data, err := json.Marshal(res) // struktura -> JSON
		if err != nil {
			log.Println("serializacja:", err)
			continue
		}
		if err := manager.Publish(ctx, cfg.RedisResultChannel, data); err != nil {
			log.Println("publikacja:", err)
		}
	}

	// response := models.TaskResponse{
	// 	TaskID: "test",
	// 	Status: "SUCCESS",
	// 	WorkerInfo: models.WorkerInfo{
	// 		WorkerID: cfg.WorkerID,
	// 		Language: "GO",
	// 	},
	// }

	// data, err := json.MarshalIndent(response, "", "  ")
	// if err != nil {
	// 	fmt.Println("błąd:", err)
	// 	return
	// }
	// fmt.Println(string(data))
}