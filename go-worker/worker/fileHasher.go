package worker

import (
	"errors"
	"go-worker/algorithms"
	"io"
	"os"
	"path/filepath"
	"time"
)

// mapa: nazwa algorytmu -> funkcja, która go liczy
var hashers = map[string]func(io.Reader) (string,error){
	"MD5": algorithms.MD5,
}

// punkt odniesienia dla zegara monotonicznego
var processStart = time.Now()

type HashOutput struct {
	Hash       string
	SizeBytes  int64
	StartedNs  int64
	FinishedNs int64
}

func HashFile(dir, filePath, algorithm string) (HashOutput, error) {
	var out HashOutput

	hasher, ok := hashers[algorithm]
	if !ok {
		return out, errors.New("unsupported algorithm: " + algorithm)
	}
	if !filepath.IsLocal(filePath) {
		return out, errors.New("invalid file path: " + filePath)
	}

	file, err := os.Open(filepath.Join(dir, filePath))
	if err != nil {
		return out, err
	}
	defer file.Close()

	info, err := file.Stat()
	if err != nil {
		return out, err
	}
	out.SizeBytes = info.Size()

	out.StartedNs = time.Since(processStart).Nanoseconds()
	out.Hash, err = hasher(file)
	out.FinishedNs = time.Since(processStart).Nanoseconds()

	return out, err
}