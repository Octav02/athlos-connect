'use client'

import React, { useState, useRef, useEffect } from 'react'
import { useChat } from '@/context/ChatContext'
import { MessageType } from '@/types/chat'

interface MessageInputProps {
    onSendMessage: (content: string, messageType?: MessageType, attachmentUrl?: string) => void
    chatRoomId: number
}

const MessageInput: React.FC<MessageInputProps> = ({ onSendMessage, chatRoomId }) => {
    const [message, setMessage] = useState('')
    const [isTyping, setIsTyping] = useState(false)
    const inputRef = useRef<HTMLTextAreaElement>(null)
    const { sendTypingStatus } = useChat()
    const typingTimeoutRef = useRef<NodeJS.Timeout | null>(null)

    useEffect(() => {
        if (inputRef.current) {
            inputRef.current.focus()
        }
    }, [])

    useEffect(() => {
        if (message && !isTyping) {
            setIsTyping(true)
            sendTypingStatus(chatRoomId, true)
        }

        if (typingTimeoutRef.current) {
            clearTimeout(typingTimeoutRef.current)
        }

        typingTimeoutRef.current = setTimeout(() => {
            if (isTyping) {
                setIsTyping(false)
                sendTypingStatus(chatRoomId, false)
            }
        }, 2000)

        return () => {
            if (typingTimeoutRef.current) {
                clearTimeout(typingTimeoutRef.current)
            }
        }
    }, [message, isTyping, chatRoomId, sendTypingStatus])

    const handleSendMessage = () => {
        if (message.trim()) {
            onSendMessage(message)
            setMessage('')
            setIsTyping(false)
            sendTypingStatus(chatRoomId, false)
        }
    }

    const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault()
            handleSendMessage()
        }
    }

    return (
        <div className="border-t p-3 bg-white">
            <div className="flex items-end space-x-2">
        <textarea
            ref={inputRef}
            className="flex-1 border rounded-lg resize-none p-2 focus:ring-2 focus:ring-blue-500 focus:border-blue-500"
            placeholder="Type a message..."
            rows={2}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            onKeyDown={handleKeyDown}
        />
                <button
                    onClick={handleSendMessage}
                    disabled={!message.trim()}
                    className={`px-4 py-2 rounded-lg font-medium ${
                        message.trim()
                            ? 'bg-blue-600 text-white hover:bg-blue-700'
                            : 'bg-gray-200 text-gray-500 cursor-not-allowed'
                    }`}
                >
                    Send
                </button>
            </div>
        </div>
    )
}

export default MessageInput