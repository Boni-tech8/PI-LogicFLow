import { Navigate, Routes, Route, NavLink, useNavigate } from 'react-router-dom'
import type { ReactNode } from 'react'
import Login from './pages/Login'
import Estoque from './pages/Estoque'
import './App.css'

function RotaProtegida({ children }: { children: ReactNode }) {
  if (!sessionStorage.getItem('logicflow_token')) {
    return <Navigate to="/login" replace />
  }

  return <>{children}</>
}

function Layout({ children }: { children: ReactNode }) {
  const navigate = useNavigate()

  function sair() {
    sessionStorage.removeItem('logicflow_token')
    sessionStorage.removeItem('logicflow_usuario')
    navigate('/login', { replace: true })
  }

  return (
    <>
      <header className="cabecalho">
        <h1>LogicFlow</h1>

        <nav>
          <NavLink to="/estoque">Estoque</NavLink>
          <NavLink to="/demandas">Demandas</NavLink>
          <button onClick={sair}>Sair</button>
        </nav>
      </header>

      {children}
    </>
  )
}

function Demandas() {
  return (
    <main className="estoque-container">
      <h2>Demandas</h2>
      <p>Suas demandas aparecerao aqui.</p>
    </main>
  )
}

function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />

      <Route
        path="/estoque"
        element={
          <RotaProtegida>
            <Layout>
              <Estoque />
            </Layout>
          </RotaProtegida>
        }
      />

      <Route
        path="/demandas"
        element={
          <RotaProtegida>
            <Layout>
              <Demandas />
            </Layout>
          </RotaProtegida>
        }
      />

      <Route path="/inicio" element={<Navigate to="/estoque" replace />} />
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}

export default App
