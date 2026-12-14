-- Keep custom photos, rates, room availability and reservation history intact.
INSERT INTO room_categories (name) VALUES ('PENTHOUSE') ON CONFLICT DO NOTHING;

INSERT INTO rooms (room_number, room_type, price_per_night, capacity)
SELECT '501', 'PENTHOUSE', 750, 5
WHERE NOT EXISTS (SELECT 1 FROM rooms WHERE room_type = 'PENTHOUSE')
ON CONFLICT (room_number) DO NOTHING;

UPDATE rooms SET description = 'Top-floor penthouse with floor-to-ceiling windows, a spacious lounge, a kitchen and views of the city skyline.'
WHERE room_number = '501' AND room_type = 'PENTHOUSE' AND trim(description) = '';

UPDATE rooms SET amenities = ARRAY['Wi-Fi','Lounge','Kitchen','City view','Air conditioning']
WHERE room_number = '501' AND room_type = 'PENTHOUSE' AND cardinality(amenities) = 0;

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/33636637/pexels-photo-33636637.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/35868664/pexels-photo-35868664.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '101' AND room_type = 'STANDARD'
  AND images = ARRAY['https://images.unsplash.com/photo-1611892440504-42a792e24d32?w=1200', 'https://images.unsplash.com/photo-1618773928121-c32242e63f39?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/8082564/pexels-photo-8082564.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/11701114/pexels-photo-11701114.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '102' AND room_type = 'STANDARD'
  AND images = ARRAY['https://images.unsplash.com/photo-1611892440504-42a792e24d32?w=1200', 'https://images.unsplash.com/photo-1618773928121-c32242e63f39?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/34672504/pexels-photo-34672504.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7061067/pexels-photo-7061067.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '201' AND room_type = 'DELUXE'
  AND images = ARRAY['https://images.unsplash.com/photo-1618773928121-c32242e63f39?w=1200', 'https://images.unsplash.com/photo-1566665797739-1674de7a421a?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/34628299/pexels-photo-34628299.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7018825/pexels-photo-7018825.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '202' AND room_type = 'DELUXE'
  AND images = ARRAY['https://images.unsplash.com/photo-1618773928121-c32242e63f39?w=1200', 'https://images.unsplash.com/photo-1566665797739-1674de7a421a?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/7061730/pexels-photo-7061730.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/40756965/pexels-photo-40756965.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/8146148/pexels-photo-8146148.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '301' AND room_type = 'SUITE'
  AND images = ARRAY['https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=1200', 'https://images.unsplash.com/photo-1590490360182-c33d57733427?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/36777575/pexels-photo-36777575.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/6077368/pexels-photo-6077368.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7587873/pexels-photo-7587873.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '302' AND room_type = 'SUITE'
  AND images = ARRAY['https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=1200', 'https://images.unsplash.com/photo-1590490360182-c33d57733427?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/34672503/pexels-photo-34672503.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/40624606/pexels-photo-40624606.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/8146161/pexels-photo-8146161.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '401' AND room_type = 'PRESIDENTIAL'
  AND images = ARRAY['https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=1200', 'https://images.unsplash.com/photo-1590490360182-c33d57733427?w=1200'];

UPDATE rooms SET images = ARRAY[
    'https://images.pexels.com/photos/7045915/pexels-photo-7045915.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7722167/pexels-photo-7722167.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7045919/pexels-photo-7045919.jpeg?auto=compress&cs=tinysrgb&w=1440',
    'https://images.pexels.com/photos/7045352/pexels-photo-7045352.jpeg?auto=compress&cs=tinysrgb&w=1440'
]
WHERE room_number = '501' AND room_type = 'PENTHOUSE'
  AND cardinality(images) = 0;
