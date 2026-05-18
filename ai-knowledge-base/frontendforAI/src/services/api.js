import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080/api';

const client = axios.create({
  baseURL: API_BASE,
  headers: {
    'Content-Type': 'application/json'
  },
  // AI generation may take a while on TinyLlama; allow plenty of time.
  timeout: 180000
});

client.interceptors.response.use(
  (resp) => resp,
  (error) => {
    // Normalize error messages from the backend ApiResponse shape.
    const data = error?.response?.data;
    const message = data?.message || error.message || 'Unknown error';
    error.userMessage = message;
    return Promise.reject(error);
  }
);

export const FileApi = {
  listFiles: async () => (await client.get('/files')).data,
  readFile: async (fileName) => (await client.get(`/files/${encodeURIComponent(fileName)}`)).data,
  createFile: async (payload) => (await client.post('/files', payload)).data,
  appendContent: async (fileName, content) =>
    (await client.put(`/files/${encodeURIComponent(fileName)}/append`, { content })).data,
  deleteFile: async (fileName) =>
    (await client.delete(`/files/${encodeURIComponent(fileName)}`)).data
};

export const ChatApi = {
  ask: async (question, fileName = null) =>
    (await client.post('/chat/ask', { question, fileName })).data
};

export const HealthApi = {
  status: async () => (await client.get('/health')).data
};

export default client;
