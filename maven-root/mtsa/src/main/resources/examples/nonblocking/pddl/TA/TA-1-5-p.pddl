(define
  (problem Goal)
  (:domain DirectedController)
  (:init
    (at $0 $AgencyMonitor)
    (at $0 $Agency)
    (at $0 $ServiceMonitor-0)
    (at $0 $Service-0)
  )
  (:goal
    (and
      (status event)
      (hoop $AgencyMonitor)
      (hoop $Agency)
      (hoop $ServiceMonitor-0)
      (hoop $Service-0)
    )
  )
)
