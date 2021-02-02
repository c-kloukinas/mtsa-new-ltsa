(define
  (problem Goal)
  (:domain DirectedController)
  (:init
    (at $0 $Machine-0)
    (at $0 $TU)
    (at $0 $Machine-1)
    (at $0 $Buffer-2)
    (at $0 $Buffer-1)
  )
  (:goal
    (and
      (status event)
      (hoop $Machine-0)
      (hoop $TU)
      (hoop $Machine-1)
      (hoop $Buffer-2)
      (hoop $Buffer-1)
    )
  )
)
