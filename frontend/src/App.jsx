import { createBrowserRouter, RouterProvider } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import TaskList from './pages/TaskList';
import TaskDetail from './pages/TaskDetail';
import TaskForm from './pages/TaskForm';
import AgentChat from './pages/AgentChat';
import StudyLog from './pages/StudyLog';
import Analytics from './pages/Analytics';
import Settings from './pages/Settings';

const router = createBrowserRouter([
  { path: '/login', element: <Login /> },
  {
    path: '/',
    element: <ProtectedRoute />,
    children: [
      {
        element: <Layout />,
        children: [
          { index: true, element: <Dashboard /> },
          { path: 'tasks', element: <TaskList /> },
          { path: 'tasks/new', element: <TaskForm /> },
          { path: 'tasks/:id', element: <TaskDetail /> },
          { path: 'tasks/:id/edit', element: <TaskForm /> },
          { path: 'chat', element: <AgentChat /> },
          { path: 'study', element: <StudyLog /> },
          { path: 'analytics', element: <Analytics /> },
          { path: 'settings', element: <Settings /> },
        ],
      },
    ],
  },
]);

export default function App() {
  return <RouterProvider router={router} />;
}
