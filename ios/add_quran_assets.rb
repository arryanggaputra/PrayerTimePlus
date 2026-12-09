require 'xcodeproj'

project_path = 'prayertimeplus.xcodeproj'
project = Xcodeproj::Project.open(project_path)
target_name = 'prayertimeplus'

target = project.targets.find { |t| t.name == target_name }
if target.nil?
  puts "Target #{target_name} not found"
  exit 1
end

assets = [
  'prayertimeplus/indopak.ttf',
  'prayertimeplus/surah_name_v4.ttf',
  'prayertimeplus/uthmanic_hafs_v22.ttf',
  'prayertimeplus/bismillah.svg'
]

assets.each do |file_path|
  file_ref = project.files.find { |f| f.path == file_path }
  
  if file_ref
    puts "Found existing file reference: #{file_ref.path}"
  else
    puts "Creating new file reference for #{file_path}..."
    file_ref = project.main_group.new_reference(file_path)
  end

  resources_phase = target.resources_build_phase
  existing_build_file = resources_phase.files.find { |bf| bf.file_ref == file_ref }

  if existing_build_file
    puts "File #{file_path} already in resources build phase"
  else
    resources_phase.add_file_reference(file_ref)
    puts "Added #{file_path} to resources build phase"
  end
end

project.save
puts "Project saved successfully with new Quran assets"
