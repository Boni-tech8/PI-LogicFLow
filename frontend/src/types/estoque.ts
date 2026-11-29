export interface Usuario {
  id: number
  nome: string
  telefone: string
  tipoPerfil: 'CONFECCAO' | 'FACCAO' | 'ADMIN'
}

export interface LoginResponse {
  token: string
  tipo: string
  expiraEmMinutos: number
  usuario: Usuario
}

export interface Produto {
  id: number
  nome: string
  sku: string
  descricao: string | null
  estoqueMinimo: number
  criadoEm: string
}

export interface Lote {
  id: number
  produtoId: number
  produtoNome: string
  codigo: string
  quantidade: number
  qrCode: string
  criadoEm: string
}

export interface Movimentacao {
  id: number
  loteId: number
  tipo: 'ENTRADA' | 'SAIDA'
  quantidade: number
  observacao: string | null
  criadoEm: string
}

export interface Dashboard {
  totalProdutos: number
  totalLotes: number
  totalUnidades: number
  produtosEstoqueBaixo: number
}

export interface QRCode {
  loteId: number
  codigo: string
  criadoEm: string
}
