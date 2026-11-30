import { useEffect, useState } from 'react'
import type { FormEvent, ChangeEvent } from 'react'

import api, { mensagemErro } from '../services/api'
import type { Produto, Lote, Dashboard } from '../types/estoque'

export default function Estoque() {
  const [produtos, setProdutos] = useState<Produto[]>([])
  const [lotes, setLotes] = useState<Lote[]>([])
  const [dashboard, setDashboard] = useState<Dashboard | null>(null)
  const [selecionado, setSelecionado] = useState<Lote | null>(null)
  const [qrImagem, setQrImagem] = useState('')
  const [codigoQR, setCodigoQR] = useState('')
  const [erro, setErro] = useState('')
  const [sucesso, setSucesso] = useState('')
  const [ocupado, setOcupado] = useState(false)

  const [buscaSku, setBuscaSku] = useState('')
  const [apenasEstoqueBaixo, setApenasEstoqueBaixo] = useState(false)

  const saldoPorProduto = new Map<number, number>()

  for (const lote of lotes) {
    saldoPorProduto.set(
      lote.produtoId,
      (saldoPorProduto.get(lote.produtoId) ?? 0) + lote.quantidade
    )
  }

  const produtosFiltrados = produtos.filter((produto) => {
    const saldo = saldoPorProduto.get(produto.id) ?? 0
    const estoqueBaixo = saldo <= produto.estoqueMinimo

    const correspondeSku = produto.sku
      .toLowerCase()
      .includes(buscaSku.trim().toLowerCase())

    return correspondeSku && (!apenasEstoqueBaixo || estoqueBaixo)
  })

  const lotesFiltrados = lotes.filter((lote) =>
    produtosFiltrados.some((produto) => produto.id === lote.produtoId)
  )



  async function carregar() {
    const [p, l, d] = await Promise.all([
      api.get<Produto[]>('/estoque/produtos'),
      api.get<Lote[]>('/estoque/lotes'),
      api.get<Dashboard>('/estoque/dashboard'),
    ])

    setProdutos(p.data)
    setLotes(l.data)
    setDashboard(d.data)
  }

  useEffect(() => {
    Promise.resolve().then(carregar).catch((error) => setErro(mensagemErro(error)))
  }, [])

  useEffect(() => {
    return () => {
      if (qrImagem) URL.revokeObjectURL(qrImagem)
    }
  }, [qrImagem])

  async function executar(acao: () => Promise<void>, mensagem: string) {
    setErro('')
    setSucesso('')
    setOcupado(true)

    try {
      await acao()
      setSucesso(mensagem)
    } catch (error) {
      setErro(mensagemErro(error))
    } finally {
      setOcupado(false)
    }
  }

  async function cadastrarProduto(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const form = event.currentTarget
    const dados = new FormData(form)

    await executar(async () => {
      await api.post('/estoque/produtos', {
        nome: dados.get('nome'),
        sku: dados.get('sku'),
        descricao: dados.get('descricao'),
        estoqueMinimo: Number(dados.get('estoqueMinimo')),
      })

      form.reset()
      await carregar()
    }, 'Produto cadastrado com sucesso!')
  }

  async function cadastrarLote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const form = event.currentTarget
    const dados = new FormData(form)

    await executar(async () => {
      await api.post('/estoque/lotes', {
        produtoId: Number(dados.get('produtoId')),
        codigo: dados.get('codigo'),
        quantidadeInicial: Number(dados.get('quantidadeInicial')),
      })

      form.reset()
      await carregar()
    }, 'Lote cadastrado com sucesso!')
  }

  async function mostrarQR(lote: Lote) {
    await executar(async () => {
      const { data } = await api.get<Blob>(
        `/estoque/lotes/${lote.id}/qrcode/imagem`,
        { responseType: 'blob' },
      )

      setSelecionado(lote)
      setQrImagem(URL.createObjectURL(data))
    }, 'QR Code carregado!')
  }

  async function movimentar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (!selecionado) return

    const form = event.currentTarget
    const dados = new FormData(form)
    const id = selecionado.id

    await executar(async () => {
      await api.post(`/estoque/lotes/${id}/movimentacoes`, {
        tipo: dados.get('tipo'),
        quantidade: Number(dados.get('quantidade')),
        observacao: dados.get('observacao'),
      })

      const { data } = await api.get<Lote>(`/estoque/lotes/${id}`)

      setSelecionado(data)
      form.reset()
      await carregar()
    }, 'Movimentacao registrada com sucesso!')
  }

  async function localizarQR(codigo: string) {
    const { data } = await api.get<Lote>(
      `/estoque/qrcode/${encodeURIComponent(codigo.trim())}`,
    )

    setSelecionado(data)
    setQrImagem('')
  }

  async function consultarQR(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    await executar(async () => {
      await localizarQR(codigoQR)
    }, 'Lote localizado!')
  }

  async function lerImagem(event: ChangeEvent<HTMLInputElement>) {
    const arquivo = event.target.files?.[0]

    if (!arquivo) return

    await executar(async () => {
      const { Html5Qrcode } = await import('html5-qrcode')
      const leitor = new Html5Qrcode('qr-reader')

      try {
        const codigo = await leitor.scanFile(arquivo, false)
        setCodigoQR(codigo)
        await localizarQR(codigo)
      } finally {
        leitor.clear()
      }
    }, 'QR Code identificado com sucesso!')

    event.target.value = ''
  }

  return (
    <main className="estoque-container">
      <h2>Gestao de estoque</h2>

      {erro && <p className="mensagem-erro" role="alert">{erro}</p>}
      {sucesso && <p className="mensagem-sucesso" role="status">{sucesso}</p>}

      <section className="dashboard-grid">
        <article>
          <span>Produtos</span>
          <strong>{dashboard?.totalProdutos ?? 0}</strong>
        </article>

        <article>
          <span>Lotes</span>
          <strong>{dashboard?.totalLotes ?? 0}</strong>
        </article>

        <article>
          <span>Unidades</span>
          <strong>{dashboard?.totalUnidades ?? 0}</strong>
        </article>

        <article>
          <span>Estoque baixo</span>
          <strong>{dashboard?.produtosEstoqueBaixo ?? 0}</strong>
        </article>
      </section>

      <section className="estoque-card">
        <h3>Cadastrar produto</h3>

        <form onSubmit={cadastrarProduto}>
          <input name="nome" placeholder="Nome do produto" required />
          <input name="sku" placeholder="SKU" required />
          <input name="descricao" placeholder="Descricao" />

          <label>Estoque minimo</label>
          <input name="estoqueMinimo" type="number" min="0" defaultValue="0" required />

          <button disabled={ocupado}>Cadastrar produto</button>
        </form>
      </section>

      <section className="estoque-card">
        <h3>Cadastrar lote</h3>

        <form onSubmit={cadastrarLote}>
          <select name="produtoId" required defaultValue="">
            <option value="" disabled>Selecione um produto</option>

            {produtos.map((produto) => (
              <option key={produto.id} value={produto.id}>
                {produto.nome} - {produto.sku}
              </option>
            ))}
          </select>

          <input name="codigo" placeholder="Codigo do lote" required />

          <label>Quantidade inicial</label>
          <input name="quantidadeInicial" type="number" min="1" required />

          <button disabled={ocupado || produtos.length === 0}>
            Cadastrar lote
          </button>
        </form>
      </section>

<section className="estoque-card">
  <h3>Consulta de estoque</h3>

  <div className="estoque-filtros">
    <input
      type="search"
      value={buscaSku}
      onChange={(event) => setBuscaSku(event.target.value)}
      placeholder="Buscar por SKU..."
      aria-label="Buscar produto por SKU"
    />

    <label className="estoque-filtro-checkbox">
      <input
        type="checkbox"
        checked={apenasEstoqueBaixo}
        onChange={(event) =>
          setApenasEstoqueBaixo(event.target.checked)
        }
      />
      Apenas estoque baixo
    </label>
  </div>

  <p role="status">
    {produtosFiltrados.length} de {produtos.length} produtos encontrados
  </p>

  {produtosFiltrados.length === 0 && (
    <p>Nenhum produto encontrado.</p>
  )}

  <div className="tabela-container">
    <table>
      <thead>
        <tr>
          <th>Produto</th>
          <th>SKU</th>
          <th>Estoque atual</th>
          <th>Estoque minimo</th>
          <th>Situacao</th>
        </tr>
      </thead>

      <tbody>
        {produtosFiltrados.map((produto) => {
          const saldo = saldoPorProduto.get(produto.id) ?? 0
          const estoqueBaixo = saldo <= produto.estoqueMinimo

          return (
            <tr
              key={produto.id}
              className={estoqueBaixo ? 'estoque-linha-alerta' : ''}
            >
              <td>{produto.nome}</td>
              <td>{produto.sku}</td>
              <td>{saldo}</td>
              <td>{produto.estoqueMinimo}</td>
              <td>
                <span
                  className={
                    estoqueBaixo
                      ? 'estoque-status-alerta'
                      : 'estoque-status-normal'
                  }
                >
                  {estoqueBaixo ? 'Estoque baixo' : 'Normal'}
                </span>
              </td>
            </tr>
          )
        })}
      </tbody>
    </table>
  </div>
</section>

      <section className="estoque-card">
        <h3>Lotes cadastrados</h3>

        {lotesFiltrados.length === 0 && <p>Nenhum lote encontrado.</p>}

        <div className="tabela-container">
          <table>
            <thead>
              <tr>
                <th>Lote</th>
                <th>Produto</th>
                <th>Quantidade</th>
                <th>QR Code</th>
              </tr>
            </thead>

            <tbody>
              {lotesFiltrados.map((lote) => (
                <tr key={lote.id}>
                  <td>{lote.codigo}</td>
                  <td>{lote.produtoNome}</td>
                  <td>{lote.quantidade}</td>
                  <td>
                    <button
                      disabled={ocupado}
                      onClick={() => mostrarQR(lote)}
                    >
                      Visualizar QR
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="estoque-card">
        <h3>Leitura de QR Code</h3>

        <form onSubmit={consultarQR}>
          <input
            value={codigoQR}
            onChange={(event) => setCodigoQR(event.target.value)}
            placeholder="Informe o codigo QR"
            required
          />

          <button disabled={ocupado}>Localizar lote</button>
        </form>

        <label>Ou selecione uma imagem do QR Code</label>

        <input
          type="file"
          accept="image/*"
          onChange={lerImagem}
          disabled={ocupado}
        />

        <div id="qr-reader" />
      </section>

      {selecionado && (
        <section className="estoque-card">
          <h3>Lote: {selecionado.codigo}</h3>

          <p>Produto: {selecionado.produtoNome}</p>
          <p>Quantidade atual: {selecionado.quantidade}</p>
          <p>Codigo QR: {selecionado.qrCode}</p>

          {qrImagem && (
            <div>
              <img src={qrImagem} alt="QR Code do lote" width="200" />

              <a href={qrImagem} download={`${selecionado.codigo}.png`}>
                Baixar QR Code
              </a>
            </div>
          )}

          <h3>Registrar movimentacao</h3>

          <form onSubmit={movimentar}>
            <select name="tipo">
              <option value="ENTRADA">Entrada</option>
              <option value="SAIDA">Saida</option>
            </select>

            <input
              name="quantidade"
              type="number"
              min="1"
              placeholder="Quantidade"
              required
            />

            <input name="observacao" placeholder="Observacao" />

            <button disabled={ocupado}>
              Registrar movimentacao
            </button>
          </form>
        </section>
      )}
    </main>
  )
}

