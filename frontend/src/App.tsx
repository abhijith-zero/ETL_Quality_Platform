import { Navigate, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import DataSourcesPage from './pages/DataSourcesPage'
import SuitesPage from './pages/SuitesPage'
import SuiteDetailPage from './pages/SuiteDetailPage'
import ExecutionPage from './pages/ExecutionPage'

function App() {
  return (
    <Layout>
      <Routes>
        <Route path="/" element={<Navigate to="/suites" replace />} />
        <Route path="/datasources" element={<DataSourcesPage />} />
        <Route path="/suites" element={<SuitesPage />} />
        <Route path="/suites/:suiteId" element={<SuiteDetailPage />} />
        <Route path="/suites/:suiteId/executions/:executionId" element={<ExecutionPage />} />
      </Routes>
    </Layout>
  )
}

export default App
