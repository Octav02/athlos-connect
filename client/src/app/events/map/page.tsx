'use client'

import { useState } from 'react'
import dynamic from 'next/dynamic'
import Link from 'next/link'
import 'leaflet/dist/leaflet.css'

const EventsMapClient = dynamic(
    () => import('@/components/EventsMapClient'),
    { ssr: false }
)

export default function EventsMapPage() {
    const [filterActivity, setFilterActivity] = useState('ALL')
    const activityTypes = [
        'ALL','BASKETBALL','SOCCER','TENNIS','RUNNING','CYCLING','YOGA','OTHER'
    ]

    return (
        <div className="h-screen flex flex-col">
            <div className="bg-white shadow-sm border-b">
                <div className="container mx-auto px-4 py-4">
                    <div className="flex justify-between items-center">
                        <div className="flex items-center gap-4">
                            <Link href="/events"
                                  className="inline-flex items-center text-blue-600 hover:text-blue-800">
                                <svg xmlns="http://www.w3.org/2000/svg"
                                     className="h-5 w-5 mr-1"
                                     viewBox="0 0 20 20"
                                     fill="currentColor">
                                    <path fillRule="evenodd"
                                          clipRule="evenodd"
                                          d="M9.707 16.707a1 1 0 01-1.414 0l-6-6a1 1 0 010-1.414l6-6
                           a1 1 0 011.414 1.414L5.414 9H17a1 1 0 110 2H5.414
                           l4.293 4.293a1 1 0 010 1.414z" />
                                </svg>
                                Back to Events
                            </Link>
                            <h1 className="text-2xl font-bold">Events Map</h1>
                        </div>

                        <div className="flex items-center gap-2">
                            <label className="text-sm font-medium text-gray-700">
                                Filter by activity:
                            </label>
                            <select value={filterActivity}
                                    onChange={e => setFilterActivity(e.target.value)}
                                    className="px-3 py-1 border border-gray-300 rounded-md
                                 focus:outline-none focus:ring-blue-500
                                 focus:border-blue-500">
                                {activityTypes.map(type => (
                                    <option key={type} value={type}>
                                        {type === 'ALL' ? 'All Activities' : type}
                                    </option>
                                ))}
                            </select>
                        </div>
                    </div>
                </div>
            </div>

            <div className="flex-1 relative">
                <EventsMapClient filterActivity={filterActivity} />
            </div>
        </div>
    )
}
