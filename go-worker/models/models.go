package models

type TaskRequest struct {
	JobID 		string `json:"jobId"`
	TaskID    	string `json:"taskId"`
    Algorithm 	string `json:"algorithm"`
    FilePath  	string `json:"filePath"`
}

type WorkerInfo struct {
    WorkerID string `json:"workerId"`
    Language string `json:"language"`
}

type HashResult struct {
    FilePath      string `json:"filePath"`
    Hash          string `json:"hash"`
    FileSizeBytes int64  `json:"fileSizeBytes"`
}

type Metrics struct {
    StartedAtMonotonicNs  int64 `json:"startedAtMonotonicNs"`
    FinishedAtMonotonicNs int64 `json:"finishedAtMonotonicNs"`
    CPUTimeNs              int64 `json:"cpuTimeNs"`
}

type TaskResponse struct {
    JobID        string       `json:"jobId"`
    TaskID       string       `json:"taskId"`
    Status       string       `json:"status"`
    WorkerInfo   WorkerInfo   `json:"workerInfo"`
    Result       *HashResult  `json:"result"`
    Metrics      *Metrics     `json:"metrics"`
    ErrorMessage *string      `json:"errorMessage"`
}