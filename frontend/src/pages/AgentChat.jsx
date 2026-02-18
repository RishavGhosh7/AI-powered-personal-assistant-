import { useState } from 'react';
import { sendMessage } from '../api/agent';

export default function AgentChat() {
  const [input, setInput] = useState('');
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);

  const send = (e) => {
    e.preventDefault();
    if (!input.trim() || loading) return;
    const userMsg = input.trim();
    setInput('');
    setMessages((m) => [...m, { role: 'user', text: userMsg }]);
    setLoading(true);
    sendMessage(userMsg)
      .then((res) => {
        setMessages((m) => [
          ...m,
          {
            role: 'assistant',
            text: res.clarificationMessage || res.summary || (res.extractedTask ? `Created: ${res.extractedTask.title}` : JSON.stringify(res)),
          },
        ]);
      })
      .catch((err) => {
        setMessages((m) => [...m, { role: 'assistant', text: 'Error: ' + err.message }]);
      })
      .finally(() => setLoading(false));
  };

  return (
    <div>
      <header className="page-header">
        <h1>Agent Chat</h1>
        <p>Ask to create tasks, query upcoming work, or get a plan.</p>
      </header>

      <div className="card chat-card">
        <div className="chat-messages">
          {messages.length === 0 && (
            <p className="chat-placeholder">Send a message to start.</p>
          )}
          {messages.map((msg, i) => (
            <div
              key={i}
              className={`chat-bubble chat-bubble-${msg.role}`}
            >
              {msg.text}
            </div>
          ))}
          {loading && <p className="chat-loading">Thinking...</p>}
        </div>
        <form onSubmit={send} className="chat-form">
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Type a message..."
            className="chat-input"
          />
          <button type="submit" disabled={loading} className="primary">Send</button>
        </form>
      </div>
    </div>
  );
}
