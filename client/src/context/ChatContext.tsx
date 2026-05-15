'use client'

import { createContext, useContext, useState, useEffect, ReactNode } from 'react'
import { Client, IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useAuth } from './AuthContext'
import { ChatMessageDto, MessageType, TypingStatus } from '@/types/chat'
import { createLogger } from '@/lib/logger'

type ChatContextType = {
    isConnected: boolean
    sendMessage: (chatRoomId: number, content: string, messageType?: MessageType, attachmentUrl?: string) => void
    sendTypingStatus: (chatRoomId: number, isTyping: boolean) => void
    joinChatRoom: (chatRoomId: number) => void
    subscribeToChatRoom: (chatRoomId: number, callback: (message: ChatMessageDto) => void) => () => void
    subscribeToTypingStatus: (chatRoomId: number, callback: (status: TypingStatus) => void) => () => void
    subscribeToUserNotifications: (callback: (notification: any) => void) => () => void
}

const ChatContext = createContext<ChatContextType | undefined>(undefined)
const logger = createLogger('ChatContext')

const chatWsUrl = process.env.NEXT_PUBLIC_CHAT_WS_URL || 'http://localhost:8084/ws/chat'

export function ChatProvider({ children }: { children: ReactNode }) {
    const { user, isAuthenticated } = useAuth()
    const [stompClient, setStompClient] = useState<Client | null>(null)
    const [isConnected, setIsConnected] = useState(false)
    const [subscriptions, setSubscriptions] = useState<Map<string, { id: string, callback: Function }>>(new Map())

    useEffect(() => {
        if (!isAuthenticated || !user) {
            disconnect()
            return
        }

        connect()

        return () => {
            disconnect()
        }
    }, [isAuthenticated, user])

    const connect = () => {
        if (stompClient) {
            disconnect()
        }

        logger.info('Initializing WebSocket connection')

        const client = new Client({
            webSocketFactory: () => new SockJS(chatWsUrl),
            connectHeaders: {
                Authorization: `Bearer ${localStorage.getItem('token')}`,
            },
            debug: (str) => {
                logger.debug(str)
            },
            reconnectDelay: 5000,
            heartbeatIncoming: 4000,
            heartbeatOutgoing: 4000,
        })

        client.onConnect = () => {
            logger.info('WebSocket connected')
            setIsConnected(true)

            subscriptions.forEach((sub, destination) => {
                const subscription = client.subscribe(destination, (message: IMessage) => {
                    try {
                        const parsedMessage = JSON.parse(message.body)
                        sub.callback(parsedMessage)
                    } catch (error) {
                        logger.error('Error processing message', error)
                    }
                })
                setSubscriptions(prev => new Map(prev).set(destination, { ...sub, id: subscription.id }))
            })
        }

        client.onDisconnect = () => {
            logger.info('WebSocket disconnected')
            setIsConnected(false)
        }

        client.onStompError = (frame) => {
            logger.error('STOMP error', frame)
            setIsConnected(false)
        }

        client.activate()
        setStompClient(client)
    }

    const disconnect = () => {
        if (stompClient && stompClient.active) {
            logger.info('Disconnecting WebSocket')
            stompClient.deactivate()
        }
        setStompClient(null)
        setIsConnected(false)
    }

    const sendMessage = (chatRoomId: number, content: string, messageType = MessageType.TEXT, attachmentUrl?: string) => {
        if (!stompClient || !isConnected) {
            logger.error('Cannot send message: WebSocket not connected')
            return
        }

        try {
            const message = {
                chatRoomId,
                content,
                messageType,
                attachmentUrl
            }

            stompClient.publish({
                destination: '/app/chat.sendMessage',
                body: JSON.stringify(message),
            })
        } catch (error) {
            logger.error('Error sending message', error)
        }
    }

    const sendTypingStatus = (chatRoomId: number, isTyping: boolean) => {
        if (!stompClient || !isConnected) {
            return
        }

        try {
            stompClient.publish({
                destination: `/app/chat.typing.${chatRoomId}`,
                body: JSON.stringify(isTyping),
            })
        } catch (error) {
            logger.error('Error sending typing status', error)
        }
    }

    const joinChatRoom = (chatRoomId: number) => {
        if (!stompClient || !isConnected) {
            logger.error('Cannot join chat room: WebSocket not connected')
            return
        }

        try {
            stompClient.publish({
                destination: `/app/chat.join.${chatRoomId}`,
                body: JSON.stringify({}),
            })
        } catch (error) {
            logger.error('Error joining chat room', error)
        }
    }

    const subscribeToChatRoom = (chatRoomId: number, callback: (message: ChatMessageDto) => void) => {
        if (!stompClient) {
            logger.error('Cannot subscribe: WebSocket not connected')
            return () => {}
        }

        const destination = `/topic/chat.room.${chatRoomId}`

        try {
            if (subscriptions.has(destination)) {
                return () => unsubscribe(destination)
            }

            const subscription = stompClient.subscribe(destination, (message: IMessage) => {
                try {
                    const parsedMessage = JSON.parse(message.body)
                    callback(parsedMessage)
                } catch (error) {
                    logger.error('Error processing message', error)
                }
            })

            setSubscriptions(prev => new Map(prev).set(destination, { id: subscription.id, callback }))

            return () => unsubscribe(destination)
        } catch (error) {
            logger.error('Error subscribing to chat room', error)
            return () => {}
        }
    }

    const subscribeToTypingStatus = (chatRoomId: number, callback: (status: TypingStatus) => void) => {
        if (!stompClient) {
            logger.error('Cannot subscribe: WebSocket not connected')
            return () => {}
        }

        const destination = `/topic/chat.room.${chatRoomId}.typing`

        try {
            if (subscriptions.has(destination)) {
                return () => unsubscribe(destination)
            }

            const subscription = stompClient.subscribe(destination, (message: IMessage) => {
                try {
                    const parsedMessage = JSON.parse(message.body)
                    callback(parsedMessage)
                } catch (error) {
                    logger.error('Error processing typing status', error)
                }
            })

            setSubscriptions(prev => new Map(prev).set(destination, { id: subscription.id, callback }))

            return () => unsubscribe(destination)
        } catch (error) {
            logger.error('Error subscribing to typing status', error)
            return () => {}
        }
    }

    const subscribeToUserNotifications = (callback: (notification: any) => void) => {
        if (!stompClient || !user) {
            logger.error('Cannot subscribe: WebSocket not connected or user not logged in')
            return () => {}
        }

        const destination = `/user/${user.id}/queue/messages`

        try {
            if (subscriptions.has(destination)) {
                return () => unsubscribe(destination)
            }

            const subscription = stompClient.subscribe(destination, (message: IMessage) => {
                try {
                    const parsedMessage = JSON.parse(message.body)
                    callback(parsedMessage)
                } catch (error) {
                    logger.error('Error processing notification', error)
                }
            })

            setSubscriptions(prev => new Map(prev).set(destination, { id: subscription.id, callback }))

            return () => unsubscribe(destination)
        } catch (error) {
            logger.error('Error subscribing to user notifications', error)
            return () => {}
        }
    }

    const unsubscribe = (destination: string) => {
        if (!stompClient) return

        const subscription = subscriptions.get(destination)
        if (subscription) {
            try {
                stompClient.unsubscribe(subscription.id)
                setSubscriptions(prev => {
                    const newMap = new Map(prev)
                    newMap.delete(destination)
                    return newMap
                })
            } catch (error) {
                logger.error('Error unsubscribing', error)
            }
        }
    }

    return (
        <ChatContext.Provider
            value={{
                isConnected,
                sendMessage,
                sendTypingStatus,
                joinChatRoom,
                subscribeToChatRoom,
                subscribeToTypingStatus,
                subscribeToUserNotifications,
            }}
        >
            {children}
        </ChatContext.Provider>
    )
}

export function useChat() {
    const context = useContext(ChatContext)
    if (context === undefined) {
        throw new Error('useChat must be used within a ChatProvider')
    }
    return context
}