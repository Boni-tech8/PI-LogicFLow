import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import api, { mensagemErro } from '../services/api'
import type { LoginResponse } from '../types/estoque'

export default function Login() {
  const navigate = useNavigate()

  const [telefone, setTelefone] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)

  async function entrar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErro('')
    setCarregando(true)

    try {
      const { data } = await api.post<LoginResponse>('/auth/login', {
        telefone: telefone.replace(/\D/g, ''),
        senha,
      })

      sessionStorage.setItem('logicflow_token', data.token)
      sessionStorage.setItem(
        'logicflow_usuario',
        JSON.stringify(data.usuario),
      )

      navigate('/estoque', { replace: true })
    } catch (error) {
      setErro(mensagemErro(error))
    } finally {
      setCarregando(false)
    }
  }

  return (
    <main className="login-container">
      <section className="login-card">
        <h1>LogicFlow</h1>
        <p>Gestão inteligente de estoque</p>

        <form onSubmit={entrar}>
          <label htmlFor="telefone">Telefone</label>

          <input
            id="telefone"
            type="tel"
            value={telefone}
            onChange={(event) => setTelefone(event.target.value)}
            placeholder="81999999999"
            autoComplete="username"
            required
          />

          <label htmlFor="senha">Senha</label>

          <input
            id="senha"
            type="password"
            value={senha}
            onChange={(event) => setSenha(event.target.value)}
            placeholder="Digite sua senha"
            autoComplete="current-password"
            required
          />

          {erro && <p className="mensagem-erro">{erro}</p>}

          <button type="submit" disabled={carregando}>
            {carregando ? 'Entrando...' : 'Entrar'}
          </button>
        </form>
      </section>
    </main>
  )
}
