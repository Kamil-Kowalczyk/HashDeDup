package redis

import (
	"context"

	goredis "github.com/redis/go-redis/v9"
)

//Utworzenie klienta redis
type Manager struct {
	client *goredis.Client
}

func NewManager(addr string) *Manager {
	client := goredis.NewClient(&goredis.Options{Addr: addr})

	return &Manager{client: client}
}
//

//Metoda do zasubskrybowania kanalu redis
func (m *Manager) Subscribe(ctx context.Context, channel string) (*goredis.PubSub, error) {
	sub := m.client.Subscribe(ctx, channel)
	if _, err := sub.Receive(ctx); err != nil {
		sub.Close()
		return nil, err;
	}
	return sub, nil
}

//Metoda do publikowanai na kanale redis
func (m *Manager) Publish(ctx context.Context, channel string, data []byte) error {
	return m.client.Publish(ctx, channel, data).Err()
}

//Zamkniecie polaczenia z kanalem redis
func (m *Manager) Close() error {
	return m.client.Close()
}