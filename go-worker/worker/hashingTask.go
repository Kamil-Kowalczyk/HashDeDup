package worker

import "go-worker/models"

func Process(req models.TaskRequest, filesDir, workerID string) models.TaskResponse {

	// Pola wspólne dla błedu i sukcesu
	response := models.TaskResponse{
		JobID: req.JobID,
		TaskID: req.TaskID,
		WorkerInfo: models.WorkerInfo{
			WorkerID: workerID,
			Language: "GO",
		},
	}

	out, err := HashFile(filesDir, req.FilePath, req.Algorithm)
	if err != nil {
		message := err.Error()
		response.Status = "ERROR"
		response.ErrorMessage = &message
		return response
	}

	response.Status = "SUCCESS"
	response.Result = &models.HashResult{
		FilePath: req.FilePath,
		Hash: out.Hash,
		FileSizeBytes: out.SizeBytes,
	}
	response.Metrics = &models.Metrics{
		StartedAtMonotonicNs:  out.StartedNs,
		FinishedAtMonotonicNs: out.FinishedNs,
	}
	return response
}