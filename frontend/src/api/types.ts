export interface Result<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

export interface PageQuery {
  page?: number
  size?: number
}

export interface UserView {
  id: number
  username: string
  nickname: string | null
  phone: string | null
  role: string
  createdAt: string
}

export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload {
  username: string
  password: string
  nickname?: string
  phone?: string
}

export interface LoginResponse {
  token: string
  user: UserView
}

export interface CategoryView {
  id: number
  name: string
  sort: number
}

export interface LostItemView {
  id: number
  publisherId: number
  publisherName: string | null
  title: string
  categoryId: number | null
  categoryName: string | null
  color: string | null
  brand: string | null
  location: string | null
  foundTime: string | null
  description: string | null
  imageUrl: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface LostItemPayload {
  title: string
  categoryId: number | null
  color?: string | null
  brand?: string | null
  location?: string | null
  foundTime?: string | null
  description?: string | null
  imageUrl?: string | null
}

export interface LostItemQuery extends PageQuery {
  status?: string
  categoryId?: number | null
  keyword?: string
}

export interface SeekPostView {
  id: number
  userId: number
  userName: string | null
  title: string
  description: string
  imageUrl: string | null
  locationHint: string | null
  lostTime: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface SeekPostPayload {
  title: string
  description: string
  imageUrl?: string | null
  locationHint?: string | null
  lostTime?: string | null
}

export interface SeekPostQuery extends PageQuery {
  status?: string
  keyword?: string
}

export interface MatchView {
  id: number
  seekPostId: number
  lostItemId: number
  itemTitle: string
  itemLocation: string | null
  itemStatus: string | null
  score: number
  reason: string | null
  source: string | null
  feedback: string | null
  createdAt: string
}

export interface ClaimView {
  id: number
  lostItemId: number
  lostItemTitle: string
  seekPostId: number | null
  applicantId: number
  applicantName: string | null
  proof: string
  status: string
  createdAt: string
  handledAt: string | null
}

export interface ClaimPayload {
  lostItemId: number
  seekPostId?: number | null
  proof: string
}

export interface NotificationView {
  id: number
  type: string
  title: string
  content: string
  relatedId: number | null
  isRead: boolean
  createdAt: string
}

export interface SearchHit<T> {
  item: T
  score: number | null
  reason: string | null
  source: string | null
  semanticScore: number | null
  keywordScore: number | null
}

export interface SearchResult<T> {
  list: SearchHit<T>[]
  total: number
  fallback: boolean
}

export interface ConversationView {
  id: number
  targetUserId: number
  targetName: string
  lastMessage: string | null
  lastMessageAt: string | null
  unreadCount: number
  createdAt: string
  updatedAt: string
}

export interface MessageView {
  id: number
  conversationId: number
  senderId: number
  content: string
  isRead: boolean
  createdAt: string
}

export interface MessagePage {
  list: MessageView[]
  hasMore: boolean
}
