'use client'

import React, { useEffect, useState } from 'react'
import Link from 'next/link'
import { useChat } from '@/context/ChatContext'
import { chatApi } from '@/lib/api'
import { createLogger } from '@/lib/logger'

const logger = createLogger('ChatNotifications')

const ChatNotifications: React.FC = () => {
    const { subscribeToUserNotifications } = useChat()
    const [unreadCount, setUnreadCount] = useState(0)
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchUnreadCount()

        const unsubscribe = subscribeToUserNotifications((notification) => {
            if (notification.type === 'NEW_MESSAGE') {
                setUnreadCount(prev => prev + 1)
            } else if (notification.type === 'CHAT_ROOM_UPDATED') {
                fetchUnreadCount()
            }
        })

        return () => {
            unsubscribe()
        }
    }, [subscribeToUserNotifications])

    const fetchUnreadCount = async () => {
        try {
            setLoading(true)
            const response = await chatApi.getChatRooms()
            const unreadTotal = response.data.chatRooms.reduce(
                (total, room) => total + (room.unreadCount || 0),
                0
            )
            setUnreadCount(unreadTotal)
        } catch (error) {
            logger.error('Error fetching unread count', error)
        } finally {
            setLoading(false)
        }
    }

    return (
        <Link href="/chat" className="relative inline-block">
            <svg xmlns="http://www.w3.org/2000/svg" className="h-6 w-6 text-gray-600 hover:text-blue-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 10h.01M12 10h.01M16 10h.01M9 16H5a2 2 0 01-2-2V6a2 2 0 012-2h14a2 2 0 012 2v8a2 2 0 01-2 2h-5l-5 5v-5z" />
            </svg>
            {!loading && unreadCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-red-500 text-white text-xs rounded-full h-5 w-5 flex items-center justify-center">
          {unreadCount > 9 ? '9+' : unreadCount}
        </span>
            )}
        </Link>
    )
}

export default ChatNotifications