package main

import (
	"context"
	"fmt"
	"log"

	"go-worker/redis"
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
		fmt.Println("Received: ", msg.Payload)

		err := manager.Publish(ctx, cfg.RedisResultChannel, []byte("ok"))
		if err != nil {
			log.Println("Publish error:", err)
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