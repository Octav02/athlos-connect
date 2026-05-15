'use client'

import { useState, useEffect } from 'react'
import { useAuth } from '@/context/AuthContext'
import { eventsApi, EventDto } from '@/lib/api'
import Link from 'next/link'
import { createLogger } from '@/lib/logger'

const logger = createLogger('EventsPage')

export default function EventsPage() {
    const { user } = useAuth()
    const [events, setEvents] = useState<EventDto[]>([])
    const [loading, setLoading] = useState(true)
    const [participantCounts, setParticipantCounts] = useState<Record<number, number>>({})

    useEffect(() => {
        const fetchEvents = async () => {
            try {
                setLoading(true)

                const defaultLocation = {
                    latitude: 46.7712,
                    longitude: 23.6236
                }

                const response = await eventsApi.getNearbyEvents(
                    defaultLocation.latitude,
                    defaultLocation.longitude
                )
                const eventsData = response.data.content
                setEvents(eventsData)

                const counts: Record<number, number> = {}
                await Promise.all(
                    eventsData.map(async (event) => {
                        if (event.id) {
                            try {
                                const participantsResponse = await eventsApi.getEventParticipants(event.id)
                                const registeredCount = participantsResponse.data.content.filter(
                                    p => p.status === 'REGISTERED'
                                ).length
                                counts[event.id] = registeredCount
                            } catch (error) {
                                logger.error(`Failed to fetch participants for event ${event.id}`, error)
                                counts[event.id!] = 0
                            }
                        }
                    })
                )
                setParticipantCounts(counts)
            } catch (error) {
                logger.error('Failed to fetch events', error)
            } finally {
                setLoading(false)
            }
        }

        fetchEvents()
    }, [])

    return (
        <div className="min-h-screen bg-gray-50">
            <div className="container mx-auto py-8 px-4">
                <div className="mb-4">
                    <Link
                        href="/dashboard"
                        className="inline-flex items-center text-blue-600 hover:text-blue-800"
                    >
                        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-1" viewBox="0 0 20 20" fill="currentColor">
                            <path fillRule="evenodd" d="M9.707 16.707a1 1 0 01-1.414 0l-6-6a1 1 0 010-1.414l6-6a1 1 0 011.414 1.414L5.414 9H17a1 1 0 110 2H5.414l4.293 4.293a1 1 0 010 1.414z" clipRule="evenodd" />
                        </svg>
                        Back to Dashboard
                    </Link>
                </div>

                <div className="flex justify-between items-center mb-6">
                    <h1 className="text-2xl font-bold">Events</h1>
                    <div className="flex gap-3">
                        <Link
                            href="/events/map"
                            className="bg-green-600 hover:bg-green-700 text-white font-medium py-2 px-4 rounded inline-flex items-center"
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                <path fillRule="evenodd" d="M5.05 4.05a7 7 0 119.9 9.9L10 18.9l-4.95-4.95a7 7 0 010-9.9zM10 11a2 2 0 100-4 2 2 0 000 4z" clipRule="evenodd" />
                            </svg>
                            View Map
                        </Link>
                        <Link
                            href="/events/create"
                            className="bg-blue-600 hover:bg-blue-700 text-white font-medium py-2 px-4 rounded inline-flex items-center"
                        >
                            <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                <path fillRule="evenodd" d="M10 3a1 1 0 011 1v5h5a1 1 0 110 2h-5v5a1 1 0 11-2 0v-5H4a1 1 0 110-2h5V4a1 1 0 011-1z" clipRule="evenodd" />
                            </svg>
                            Create Event
                        </Link>
                    </div>
                </div>

                {loading ? (
                    <div className="flex justify-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
                    </div>
                ) : events.length === 0 ? (
                    <div className="text-center py-10">
                        <p className="text-gray-500">No events found nearby.</p>
                        <Link href="/events/create" className="text-blue-600 hover:underline mt-2 inline-block">
                            Create your first event
                        </Link>
                    </div>
                ) : (
                    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                        {events.map(event => {
                            const participantCount = event.id ? (participantCounts[event.id] ?? 0) : 0
                            return (
                                <div key={event.id} className="bg-white rounded-lg shadow-md overflow-hidden hover:shadow-lg transition-shadow">
                                    <div className="p-6">
                                        <h2 className="text-xl font-semibold mb-2 text-blue-600">{event.title}</h2>
                                        <p className="text-gray-600 mb-4 line-clamp-2">{event.description || 'No description provided.'}</p>

                                        <div className="mb-4">
                                            <div className="flex items-center text-gray-700">
                                                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                                    <path fillRule="evenodd" d="M5.05 4.05a7 7 0 119.9 9.9L10 18.9l-4.95-4.95a7 7 0 010-9.9zM10 11a2 2 0 100-4 2 2 0 000 4z" clipRule="evenodd" />
                                                </svg>
                                                <span>{event.locationName}</span>
                                            </div>

                                            <div className="flex items-center text-gray-700 mt-1">
                                                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                                    <path fillRule="evenodd" d="M6 2a1 1 0 00-1 1v1H4a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V6a2 2 0 00-2-2h-1V3a1 1 0 10-2 0v1H7V3a1 1 0 00-1-1zm0 5a1 1 0 000 2h8a1 1 0 100-2H6z" clipRule="evenodd" />
                                                </svg>
                                                <span>{new Date(event.startTime).toLocaleDateString()} at {new Date(event.startTime).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}</span>
                                            </div>

                                            <div className="flex items-center text-gray-700 mt-1">
                                                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                                                    <path d="M13 6a3 3 0 11-6 0 3 3 0 016 0zM18 8a2 2 0 11-4 0 2 2 0 014 0zM14 15a4 4 0 00-8 0v3h8v-3zM6 8a2 2 0 11-4 0 2 2 0 014 0zM16 18v-3a5.972 5.972 0 00-.75-2.906A3.005 3.005 0 0119 15v3h-3zM4.75 12.094A5.973 5.973 0 004 15v3H1v-3a3 3 0 013.75-2.906z" />
                                                </svg>
                                                <span>{participantCount}/{event.capacity} participants</span>
                                            </div>
                                        </div>

                                        <div className="flex justify-between items-center">
                                            <span className="bg-blue-100 text-blue-800 text-xs font-semibold px-2.5 py-0.5 rounded">
                                                {event.activityType}
                                            </span>
                                            <Link
                                                href={`/events/${event.id}`}
                                                className="text-blue-600 hover:text-blue-800 font-medium"
                                            >
                                                View Details
                                            </Link>
                                        </div>
                                    </div>
                                </div>
                            )
                        })}
                    </div>
                )}
            </div>
        </div>
    )
}